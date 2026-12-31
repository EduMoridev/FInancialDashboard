package com.finance.identity;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Cria a única conta autorizada ou redefine sua senha a partir de APP_INITIAL_PASSWORD; não existe cadastro público. */
@Component
class OwnerBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(OwnerBootstrap.class);

    private final UserAccountRepository users;
    private final PasswordEncoder passwords;
    private final JdbcClient jdbc;
    private final IdentityProperties properties;

    OwnerBootstrap(UserAccountRepository users, PasswordEncoder passwords, JdbcClient jdbc,
            IdentityProperties properties) {
        this.users = users;
        this.passwords = passwords;
        this.jdbc = jdbc;
        this.properties = properties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        UserAccount owner = users.findByEmail(properties.allowedEmail()).orElse(null);
        String password = properties.initialPassword();
        boolean absent = password == null || password.isBlank();
        if (absent && owner != null) {
            return;
        }
        if (absent || password.length() < 12 || password.length() > 128) {
            throw new IllegalStateException(
                    "APP_INITIAL_PASSWORD deve ter de 12 a 128 caracteres para criar a conta ou redefinir a senha.");
        }
        if (owner == null) {
            users.save(new UserAccount(properties.allowedEmail(), passwords.encode(password)));
        } else if (!passwords.matches(password, owner.getPasswordHash())) {
            owner.changePasswordHash(passwords.encode(password));
            users.save(owner);
            jdbc.sql("DELETE FROM spring_session WHERE principal_name = ?").param(owner.getId().toString()).update();
            log.warn("Senha do proprietário redefinida por APP_INITIAL_PASSWORD; sessões encerradas.");
        }
        log.warn("Remova APP_INITIAL_PASSWORD do ambiente: enquanto existir, ela define a senha a cada inicialização.");
    }
}
