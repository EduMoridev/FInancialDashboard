package com.finance.identity;

import com.finance.shared.ApiException;
import com.finance.shared.Sha256;
import java.util.Base64;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.keygen.Base64StringKeyGenerator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Link de uso único enviado por e-mail, válido por 15 minutos. O banco guarda só o hash do token. */
@Service
class PasswordRecovery {

    private static final Logger log = LoggerFactory.getLogger(PasswordRecovery.class);

    private final Base64StringKeyGenerator tokens =
            new Base64StringKeyGenerator(Base64.getUrlEncoder().withoutPadding(), 32);
    private final UserAccountRepository users;
    private final PasswordEncoder passwords;
    private final LoginThrottle throttle;
    private final JdbcClient jdbc;
    private final IdentityProperties properties;
    private final EmailProvider email;
    private final String publicUrl;

    PasswordRecovery(UserAccountRepository users, PasswordEncoder passwords, LoginThrottle throttle, JdbcClient jdbc,
            IdentityProperties properties, ObjectProvider<EmailProvider> email,
            @Value("${app.public-url:}") String publicUrl) {
        this.users = users;
        this.passwords = passwords;
        this.throttle = throttle;
        this.jdbc = jdbc;
        this.properties = properties;
        this.email = email.getIfAvailable();
        this.publicUrl = publicUrl;
    }

    boolean isEnabled() {
        return email != null;
    }

    /** Em segundo plano: nem o tempo de resposta revela se a conta existe. */
    void sendLink(String address) {
        Thread.startVirtualThread(() -> {
            try {
                if (address.equals(properties.allowedEmail())) {
                    users.findByEmail(address).ifPresent(this::sendLink);
                }
            } catch (RuntimeException ex) {
                log.error("Falha ao enviar o e-mail de recuperação de senha", ex);
            }
        });
    }

    private void sendLink(UserAccount user) {
        String token = tokens.generateKey();
        // Um token por usuário: pedir outro link invalida o anterior.
        jdbc.sql("""
                INSERT INTO password_reset_tokens (user_id, token_hash, expires_at)
                VALUES (?, ?, now() + interval '15 minutes')
                ON CONFLICT (user_id) DO UPDATE SET token_hash = excluded.token_hash, expires_at = excluded.expires_at
                """).params(user.getId(), Sha256.hex(token)).update();
        // O token vai no fragmento (#), que o navegador não envia a servidores nem registra em logs de acesso.
        email.send(user.getEmail(), "Redefinir sua senha", """
                Para criar uma nova senha no Financial Dashboard, abra o link abaixo em até 15 minutos:

                %s/reset-password#%s

                Se você não pediu isso, ignore este e-mail: sua senha continua a mesma.
                """.formatted(publicUrl, token));
    }

    @Transactional
    void reset(String token, String newPassword) {
        // Apagar e ler no mesmo comando garante uso único, mesmo com pedidos simultâneos.
        UUID userId = jdbc.sql("""
                DELETE FROM password_reset_tokens WHERE token_hash = ? AND expires_at > now() RETURNING user_id
                """).param(Sha256.hex(token)).query(UUID.class).optional()
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "INVALID_RESET_TOKEN",
                        "Link inválido ou expirado."));
        UserAccount user = users.findById(userId).orElseThrow();
        user.changePasswordHash(passwords.encode(newPassword));
        jdbc.sql("DELETE FROM spring_session WHERE principal_name = ?").param(userId.toString()).update();
        // Quem esqueceu a senha costuma chegar aqui bloqueado por tentativas erradas.
        throttle.reset(user.getEmail());
    }
}
