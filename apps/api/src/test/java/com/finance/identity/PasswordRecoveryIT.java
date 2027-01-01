package com.finance.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.finance.shared.Sha256;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;

@Import(PasswordRecoveryIT.CapturedEmail.class)
@TestPropertySource(properties = "app.public-url=https://financas.exemplo.test")
class PasswordRecoveryIT extends HttpIT {

    private static final String NEW_PASSWORD = "outra-senha-ficticia";
    private static final BlockingQueue<String> inbox = new LinkedBlockingQueue<>();

    @Autowired
    private PasswordEncoder passwords;

    @BeforeEach
    void startWithTheKnownPasswordAndNoLinks() {
        inbox.clear();
        jdbc.sql("DELETE FROM password_reset_tokens").update();
        jdbc.sql("UPDATE users SET password_hash = ?").param(passwords.encode(PASSWORD)).update();
    }

    @Test
    void linkChangesThePasswordAndEndsEverySession() throws Exception {
        String openSession = ownerSession();
        String token = requestLink();

        assertThat(resetPassword(token, NEW_PASSWORD).statusCode()).isEqualTo(204);

        assertThat(me(openSession).statusCode()).isEqualTo(401);
        assertProblem(login(OWNER, PASSWORD, ORIGIN, null), 401, "INVALID_CREDENTIALS");
        assertThat(login(OWNER, NEW_PASSWORD, ORIGIN, null).statusCode()).isEqualTo(204);
    }

    @Test
    void linkWorksOnlyOnceAndIsStoredAsAHash() throws Exception {
        String token = requestLink();
        assertThat(jdbc.sql("SELECT token_hash FROM password_reset_tokens").query(String.class).single())
                .isEqualTo(Sha256.hex(token));

        assertThat(resetPassword(token, NEW_PASSWORD).statusCode()).isEqualTo(204);

        assertProblem(resetPassword(token, "terceira-senha-ficticia"), 400, "INVALID_RESET_TOKEN");
    }

    @Test
    void expiredAndReplacedLinksAreRefused() throws Exception {
        String replaced = requestLink();
        String current = requestLink();
        assertProblem(resetPassword(replaced, NEW_PASSWORD), 400, "INVALID_RESET_TOKEN");

        jdbc.sql("UPDATE password_reset_tokens SET expires_at = expires_at - interval '15 minutes'").update();
        assertProblem(resetPassword(current, NEW_PASSWORD), 400, "INVALID_RESET_TOKEN");

        assertThat(login(OWNER, PASSWORD, ORIGIN, null).statusCode()).isEqualTo(204);
    }

    @Test
    void shortPasswordDoesNotSpendTheLink() throws Exception {
        String token = requestLink();

        assertProblem(resetPassword(token, "curta"), 400, "BAD_REQUEST");

        assertThat(resetPassword(token, NEW_PASSWORD).statusCode()).isEqualTo(204);
    }

    @Test
    void unknownEmailGetsTheSameAnswerAndNoLink() throws Exception {
        HttpResponse<String> unknown = forgotPassword("ninguem@exemplo.test", ORIGIN);

        assertThat(unknown.statusCode()).isEqualTo(204);
        assertThat(unknown.body()).isEmpty();
        assertThat(inbox.poll(500, TimeUnit.MILLISECONDS)).isNull();
    }

    @Test
    void requestsAreLimitedEvenFromDifferentOrigins() throws Exception {
        for (int i = 1; i <= 5; i++) {
            assertThat(forgotPassword(OWNER, "203.0.113." + i).statusCode()).isEqualTo(204);
        }

        assertProblem(forgotPassword(OWNER, "203.0.113.6"), 429, "TOO_MANY_ATTEMPTS");
    }

    @Test
    void newPasswordWorksEvenAfterTooManyWrongAttempts() throws Exception {
        for (int i = 0; i < 6; i++) {
            login(OWNER, "senha-errada-qualquer", ORIGIN, null);
        }
        assertProblem(login(OWNER, PASSWORD, ORIGIN, null), 429, "TOO_MANY_ATTEMPTS");

        resetPassword(requestLink(), NEW_PASSWORD);

        assertThat(login(OWNER, NEW_PASSWORD, ORIGIN, null).statusCode()).isEqualTo(204);
    }

    private String requestLink() throws Exception {
        assertThat(forgotPassword(OWNER, ORIGIN).statusCode()).isEqualTo(204);
        Matcher link = Pattern.compile("https://financas\\.exemplo\\.test/reset-password#([\\w-]{43})\\s")
                .matcher(inbox.poll(5, TimeUnit.SECONDS));
        assertThat(link.find()).isTrue();
        return link.group(1);
    }

    private HttpResponse<String> forgotPassword(String email, String origin) throws Exception {
        return post("/api/v1/auth/forgot-password", "{\"email\":\"%s\"}".formatted(email), origin);
    }

    private HttpResponse<String> resetPassword(String token, String password) throws Exception {
        return post("/api/v1/auth/reset-password",
                "{\"token\":\"%s\",\"password\":\"%s\"}".formatted(token, password), ORIGIN);
    }

    private HttpResponse<String> post(String path, String body, String origin) throws Exception {
        return send(withCsrf(request(path).header("Content-Type", "application/json")
                .header("X-Forwarded-For", origin).POST(BodyPublishers.ofString(body)), null));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class CapturedEmail {

        /** MOCK: guarda o texto em memória e só aceita o endereço do proprietário. */
        @Bean
        EmailProvider capturedEmail() {
            return (to, subject, text) -> {
                assertThat(to).isEqualTo(OWNER);
                inbox.add(text);
            };
        }
    }
}
