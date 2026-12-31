package com.finance.identity;

import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Conta Google vinculada a cada usuário, reconhecida pelo `sub`, que não muda se o e-mail mudar. */
@Component
class GoogleIdentities {

    private final JdbcClient jdbc;
    private final IdentityProperties properties;

    GoogleIdentities(JdbcClient jdbc, IdentityProperties properties) {
        this.jdbc = jdbc;
        this.properties = properties;
    }

    Optional<String> findAllowedUser(String subject) {
        return jdbc.sql("""
                SELECT u.id FROM auth_identities i JOIN users u ON u.id = i.user_id
                WHERE i.provider = 'google' AND i.subject = ? AND u.email = ?
                """).params(subject, properties.allowedEmail()).query(UUID.class).optional().map(UUID::toString);
    }

    boolean isLinked(String userId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM auth_identities WHERE provider = 'google' AND user_id = ?)")
                .param(UUID.fromString(userId)).query(Boolean.class).single();
    }

    /** Vincular de novo troca a conta anterior. */
    void link(String userId, String subject, String verifiedEmail) {
        jdbc.sql("""
                INSERT INTO auth_identities (id, user_id, provider, subject, verified_email, created_at)
                VALUES (?, ?, 'google', ?, ?, now())
                ON CONFLICT (user_id, provider) DO UPDATE
                SET subject = excluded.subject, verified_email = excluded.verified_email, created_at = now()
                """).params(UUID.randomUUID(), UUID.fromString(userId), subject, verifiedEmail).update();
    }
}
