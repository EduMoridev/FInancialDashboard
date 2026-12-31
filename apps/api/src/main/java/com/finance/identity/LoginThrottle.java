package com.finance.identity;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.web.ErrorResponseException;

/** Cinco tentativas por e-mail e origem a cada 15 minutos, contadas antes de verificar a senha. */
@Component
class LoginThrottle {

    private static final int MAX_ATTEMPTS = 5;

    private final JdbcClient jdbc;

    LoginThrottle(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    void registerAttempt(String email, String origin) {
        jdbc.sql("DELETE FROM login_attempts WHERE window_start <= now() - interval '15 minutes'").update();
        // Incremento atômico: tentativas simultâneas não passam do limite.
        Attempts current = jdbc.sql("""
                INSERT INTO login_attempts (email, origin, attempts, window_start) VALUES (?, ?, 1, now())
                ON CONFLICT (email, origin) DO UPDATE SET attempts = login_attempts.attempts + 1
                RETURNING attempts,
                    greatest(1, ceil(extract(epoch FROM window_start + interval '15 minutes' - now())))::int AS retry_after
                """).params(email, origin).query(Attempts.class).single();
        if (current.attempts() > MAX_ATTEMPTS) {
            throw new TooManyAttemptsException(current.retryAfter());
        }
    }

    void reset(String email, String origin) {
        jdbc.sql("DELETE FROM login_attempts WHERE email = ? AND origin = ?").params(email, origin).update();
    }

    record Attempts(int attempts, int retryAfter) {
    }

    static class TooManyAttemptsException extends ErrorResponseException {

        TooManyAttemptsException(int retryAfterSeconds) {
            super(HttpStatus.TOO_MANY_REQUESTS,
                    ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, "Muitas tentativas de login."), null);
            getBody().setProperty("code", "TOO_MANY_ATTEMPTS");
            getHeaders().set(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfterSeconds));
        }
    }
}
