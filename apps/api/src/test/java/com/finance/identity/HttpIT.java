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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;

/** HTTP real contra o Tomcat embutido: MockMvc não aplica a configuração de cookies nem os cabeçalhos do proxy. */
@IntegrationTest
abstract class HttpIT {

    static final String OWNER = "dono@exemplo.test";
    static final String PASSWORD = "senha-ficticia-de-teste";
    static final String SESSION = "__Host-session";
    static final String CSRF = "XSRF-TOKEN";
    static final String ORIGIN = "203.0.113.1";

    private final HttpClient http = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @Autowired
    JdbcClient jdbc;

    @BeforeEach
    void startWithoutSessionsOrAttempts() {
        jdbc.sql("DELETE FROM login_attempts").update();
        jdbc.sql("DELETE FROM spring_session").update();
    }

    /** Entra como o proprietário e devolve o cookie da sessão. */
    String ownerSession() throws Exception {
        return cookie(login(OWNER, PASSWORD, ORIGIN, null), SESSION);
    }

    HttpResponse<String> login(String email, String password, String origin, String session) throws Exception {
        return send(withCsrf(credentials(email, password).header("X-Forwarded-For", origin), session));
    }

    HttpResponse<String> me(String session) throws Exception {
        return send(request("/api/v1/auth/me").header("Cookie", session));
    }

    HttpRequest.Builder credentials(String email, String password) {
        return request("/api/v1/auth/login").header("Content-Type", "application/json")
                .POST(BodyPublishers.ofString("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)));
    }

    /** Fluxo do navegador: recebe o cookie e devolve o valor no cabeçalho. */
    HttpRequest.Builder withCsrf(HttpRequest.Builder request, String session) throws Exception {
        String token = cookie(send(request("/api/v1/auth/csrf")), CSRF);
        return request.header("Cookie", session == null ? token : token + "; " + session)
                .header("X-XSRF-TOKEN", token.substring(token.indexOf('=') + 1));
    }

    HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
        return http.send(request.build(), BodyHandlers.ofString());
    }

    static String setCookie(HttpResponse<String> response, String name) {
        return response.headers().allValues("Set-Cookie").stream()
                .filter(cookie -> cookie.startsWith(name + "=")).findFirst().orElseThrow();
    }

    static String cookie(HttpResponse<String> response, String name) {
        return setCookie(response, name).split(";")[0];
    }

    static void assertProblem(HttpResponse<String> response, int status, String code) {
        assertThat(response.statusCode()).isEqualTo(status);
        assertThat(response.headers().firstValue("Content-Type")).hasValue("application/problem+json");
        assertThat(response.body()).contains("\"code\":\"" + code + "\"").containsPattern("\"traceId\":\"[0-9a-f]{16}\"");
    }
}
