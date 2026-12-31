package com.finance.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.finance.IntegrationTest;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;

/** HTTP real contra o Tomcat embutido: MockMvc não aplica a configuração de cookies nem os cabeçalhos do proxy. */
@IntegrationTest
class AuthenticationIT {

    private static final String OWNER = "dono@exemplo.test";
    private static final String PASSWORD = "senha-ficticia-de-teste";
    private static final String WRONG_PASSWORD = "senha-errada-qualquer";
    private static final String SESSION = "__Host-session";
    private static final String CSRF = "XSRF-TOKEN";
    private static final String ORIGIN = "203.0.113.1";

    private final HttpClient http = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private PasswordEncoder passwords;

    @Autowired
    private UserAccountRepository users;

    @BeforeEach
    void clearAttempts() {
        jdbc.sql("DELETE FROM login_attempts").update();
    }

    @Test
    void ownerAccountIsStoredWithArgon2id() {
        assertThat(jdbc.sql("SELECT password_hash FROM users WHERE email = ?").param(OWNER).query(String.class).single())
                .startsWith("$argon2id$v=19$m=19456,t=2,p=1$");
    }

    @Test
    void loginOpensASessionThatIdentifiesTheOwner() throws Exception {
        HttpResponse<String> response = login("  DONO@exemplo.test ", PASSWORD, ORIGIN, null);

        assertThat(response.statusCode()).isEqualTo(204);
        assertThat(setCookie(response, SESSION))
                .contains("Path=/", "Secure", "HttpOnly", "SameSite=Lax")
                .doesNotContain("Domain=");
        assertThat(setCookie(response, CSRF)).contains("Path=/", "Secure", "SameSite=Lax").doesNotContain("HttpOnly");

        HttpResponse<String> me = me(cookie(response, SESSION));
        assertThat(me.statusCode()).isEqualTo(200);
        assertThat(me.body()).matches("\\{\"id\":\"[0-9a-f-]{36}\",\"email\":\"dono@exemplo.test\"}");
        assertThat(me.headers().firstValue("Cache-Control")).hasValueSatisfying(v -> assertThat(v).contains("no-store"));
        assertThat(jdbc.sql("SELECT DISTINCT max_inactive_interval FROM spring_session").query(Integer.class).list())
                .containsExactly(30 * 60);
    }

    @Test
    void initialPasswordResetsTheOwnerAndEndsOpenSessionsOnlyWhenItChanges() throws Exception {
        String session = cookie(login(OWNER, PASSWORD, ORIGIN, null), SESSION);

        restartWithInitialPassword(PASSWORD);
        assertThat(me(session).statusCode()).isEqualTo(200);

        try {
            restartWithInitialPassword("outra-senha-ficticia");
            assertThat(me(session).statusCode()).isEqualTo(401);
            assertThat(login(OWNER, PASSWORD, ORIGIN, null).statusCode()).isEqualTo(401);
            assertThat(login(OWNER, "outra-senha-ficticia", ORIGIN, null).statusCode()).isEqualTo(204);
        } finally {
            restartWithInitialPassword(PASSWORD);
        }
    }

    @Test
    void refusedLoginsAreIndistinguishable() throws Exception {
        jdbc.sql("INSERT INTO users VALUES (gen_random_uuid(), 'outra@exemplo.test', ?, now(), now(), 0) "
                + "ON CONFLICT DO NOTHING").param(passwords.encode(PASSWORD)).update();

        HttpResponse<String> wrongPassword = login(OWNER, WRONG_PASSWORD, ORIGIN, null);

        assertProblem(wrongPassword, 401, "INVALID_CREDENTIALS");
        assertThat(login("ninguem@exemplo.test", PASSWORD, ORIGIN, null).body()).isEqualTo(wrongPassword.body());
        assertThat(login("outra@exemplo.test", PASSWORD, ORIGIN, null).body()).isEqualTo(wrongPassword.body());
    }

    @Test
    void mutationsWithoutCsrfTokenAreForbidden() throws Exception {
        assertProblem(send(credentials(OWNER, PASSWORD)), 403, "FORBIDDEN");
    }

    @Test
    void incompleteCredentialsAreRejected() throws Exception {
        assertProblem(login("", PASSWORD, ORIGIN, null), 400, "BAD_REQUEST");
    }

    @Test
    void everythingElseRequiresASession() throws Exception {
        assertProblem(send(request("/api/v1/auth/me")), 401, "UNAUTHENTICATED");
        assertProblem(send(request("/v3/api-docs")), 401, "UNAUTHENTICATED");
        assertProblem(send(withCsrf(request("/api/v1/users").POST(BodyPublishers.noBody()), null)), 401,
                "UNAUTHENTICATED");
    }

    @Test
    void newLoginReplacesTheSessionAndTheCsrfToken() throws Exception {
        HttpResponse<String> first = login(OWNER, PASSWORD, ORIGIN, null);
        HttpResponse<String> second = login(OWNER, PASSWORD, ORIGIN, cookie(first, SESSION));

        assertThat(cookie(second, SESSION)).isNotEqualTo(cookie(first, SESSION));
        assertThat(cookie(second, CSRF)).isNotEqualTo(cookie(first, CSRF));
        assertThat(me(cookie(first, SESSION)).statusCode()).isEqualTo(401);
        assertThat(me(cookie(second, SESSION)).statusCode()).isEqualTo(200);
    }

    @Test
    void logoutRevokesTheSession() throws Exception {
        String session = cookie(login(OWNER, PASSWORD, ORIGIN, null), SESSION);

        assertThat(send(withCsrf(request("/api/v1/auth/logout").POST(BodyPublishers.noBody()), session)).statusCode())
                .isEqualTo(204);
        assertThat(me(session).statusCode()).isEqualTo(401);
    }

    @Test
    void sixthAttemptIsBlockedForThatOriginUntilTheWindowEnds() throws Exception {
        for (int attempt = 0; attempt < 5; attempt++) {
            assertThat(login(OWNER, WRONG_PASSWORD, ORIGIN, null).statusCode()).isEqualTo(401);
        }

        HttpResponse<String> blocked = login(OWNER, PASSWORD, ORIGIN, null);
        assertProblem(blocked, 429, "TOO_MANY_ATTEMPTS");
        assertThat(blocked.headers().firstValueAsLong("Retry-After").orElseThrow()).isBetween(1L, 900L);
        assertThat(login(OWNER, PASSWORD, "203.0.113.2", null).statusCode()).isEqualTo(204);

        jdbc.sql("UPDATE login_attempts SET window_start = window_start - interval '15 minutes'").update();
        assertThat(login(OWNER, PASSWORD, ORIGIN, null).statusCode()).isEqualTo(204);
    }

    @Test
    void successfulLoginClearsPreviousFailures() throws Exception {
        for (int round = 0; round < 2; round++) {
            for (int attempt = 0; attempt < 4; attempt++) {
                assertThat(login(OWNER, WRONG_PASSWORD, ORIGIN, null).statusCode()).isEqualTo(401);
            }
            assertThat(login(OWNER, PASSWORD, ORIGIN, null).statusCode()).isEqualTo(204);
        }
    }

    private void restartWithInitialPassword(String password) {
        new OwnerBootstrap(users, passwords, jdbc, new IdentityProperties(OWNER, password)).run(null);
    }

    private HttpResponse<String> login(String email, String password, String origin, String session) throws Exception {
        return send(withCsrf(credentials(email, password).header("X-Forwarded-For", origin), session));
    }

    private HttpResponse<String> me(String session) throws Exception {
        return send(request("/api/v1/auth/me").header("Cookie", session));
    }

    private HttpRequest.Builder credentials(String email, String password) {
        return request("/api/v1/auth/login").header("Content-Type", "application/json")
                .POST(BodyPublishers.ofString("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)));
    }

    /** Fluxo do navegador: recebe o cookie e devolve o valor no cabeçalho. */
    private HttpRequest.Builder withCsrf(HttpRequest.Builder request, String session) throws Exception {
        String token = cookie(send(request("/api/v1/auth/csrf")), CSRF);
        return request.header("Cookie", session == null ? token : token + "; " + session)
                .header("X-XSRF-TOKEN", token.substring(token.indexOf('=') + 1));
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
        return http.send(request.build(), BodyHandlers.ofString());
    }

    private static String setCookie(HttpResponse<String> response, String name) {
        return response.headers().allValues("Set-Cookie").stream()
                .filter(cookie -> cookie.startsWith(name + "=")).findFirst().orElseThrow();
    }

    private static String cookie(HttpResponse<String> response, String name) {
        return setCookie(response, name).split(";")[0];
    }

    private static void assertProblem(HttpResponse<String> response, int status, String code) {
        assertThat(response.statusCode()).isEqualTo(status);
        assertThat(response.headers().firstValue("Content-Type")).hasValue("application/problem+json");
        assertThat(response.body()).contains("\"code\":\"" + code + "\"");
    }
}
