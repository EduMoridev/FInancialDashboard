package com.finance.identity;

import java.time.Duration;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.stereotype.Component;

/** Minutos sem uso até a sessão expirar, por usuário. */
@Component
class IdleTimeout {

    private static final int DEFAULT_MINUTES = 30;

    private final JdbcClient jdbc;
    private final FindByIndexNameSessionRepository<? extends Session> sessions;

    IdleTimeout(JdbcClient jdbc, FindByIndexNameSessionRepository<? extends Session> sessions) {
        this.jdbc = jdbc;
        this.sessions = sessions;
    }

    int minutes(String userId) {
        return jdbc.sql("SELECT idle_minutes FROM user_settings WHERE user_id = ?").param(UUID.fromString(userId))
                .query(Integer.class).optional().orElse(DEFAULT_MINUTES);
    }

    void change(String userId, int minutes) {
        jdbc.sql("""
                INSERT INTO user_settings (user_id, idle_minutes, updated_at) VALUES (?, ?, now())
                ON CONFLICT (user_id) DO UPDATE SET idle_minutes = excluded.idle_minutes, updated_at = now()
                """).params(UUID.fromString(userId), minutes).update();
        applyToOpenSessions(sessions, userId, Duration.ofMinutes(minutes));
    }

    private static <S extends Session> void applyToOpenSessions(FindByIndexNameSessionRepository<S> sessions,
            String userId, Duration idle) {
        for (S session : sessions.findByPrincipalName(userId).values()) {
            session.setMaxInactiveInterval(idle);
            sessions.save(session);
        }
    }
}
