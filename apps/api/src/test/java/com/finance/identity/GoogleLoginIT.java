package com.finance.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.util.UriComponentsBuilder;

@ActiveProfiles("google")
class GoogleLoginIT extends HttpIT {

    private static final String SITE = "https://financas.exemplo.test";
    private static final FakeGoogle google = new FakeGoogle();

    @DynamicPropertySource
    static void useFakeGoogle(DynamicPropertyRegistry registry) {
        registry.add("APP_PUBLIC_URL", () -> SITE);
        registry.add("GOOGLE_CLIENT_ID", () -> FakeGoogle.CLIENT_ID);
        registry.add("GOOGLE_CLIENT_SECRET", () -> "segredo-ficticio");
        String provider = "spring.security.oauth2.client.provider.google.";
        registry.add(provider + "token-uri", () -> google.url("/token"));
        registry.add(provider + "jwk-set-uri", () -> google.url("/jwks"));
    }

    @BeforeEach
    void startUnlinkedWithTheOwnersGoogleAccount() {
        jdbc.sql("DELETE FROM auth_identities").update();
        google.subject = "sub-do-dono";
        google.email = "Dono@Exemplo.test";
        google.emailVerified = true;
        google.recover();
    }

    @Test
    void asksGoogleOnlyForTheIdentityOfTheRegisteredClient() throws Exception {
        HttpResponse<String> start = startLogin(null);

        assertThat(location(start)).startsWith("https://accounts.google.com/o/oauth2/v2/auth?");
        assertThat(parameter(start, "response_type")).isEqualTo("code");
        assertThat(parameter(start, "client_id")).isEqualTo(FakeGoogle.CLIENT_ID);
        assertThat(parameter(start, "scope")).isEqualTo("openid email");
        assertThat(parameter(start, "code_challenge_method")).isEqualTo("S256");
        assertThat(parameter(start, "nonce")).isNotBlank();
    }

    @Test
    void exchangesTheReceivedCodeWithTheClientSecret() throws Exception {
        HttpResponse<String> start = startLogin(null);
        callback("code=codigo-recebido&state=" + state(start), cookie(start, SESSION));

        var sent = UriComponentsBuilder.newInstance().query(google.tokenRequest).build().getQueryParams().toSingleValueMap();
        assertThat(sent).containsEntry("grant_type", "authorization_code").containsEntry("code", "codigo-recebido")
                .containsKey("code_verifier");
        assertThat(URLDecoder.decode(sent.get("redirect_uri"), StandardCharsets.UTF_8))
                .isEqualTo(SITE + "/login/oauth2/code/google");
        assertThat(google.tokenAuthorization).isEqualTo("Basic " + Base64.getEncoder()
                .encodeToString((FakeGoogle.CLIENT_ID + ":segredo-ficticio").getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void linkedAccountOpensANewSessionForTheOwner() throws Exception {
        assertThat(location(returnFromGoogle(ownerSession()))).isEqualTo(SITE + "/settings?google=linked");
        jdbc.sql("DELETE FROM spring_session").update();

        HttpResponse<String> response = returnFromGoogle(null);

        // O cookie só é enviado quando o id muda: garante que a sessão anterior ao login não foi reaproveitada.
        String session = cookie(response, SESSION);
        assertThat(location(response)).isEqualTo(SITE + "/");
        assertThat(me(session).body()).contains(OWNER);
        assertThat(send(request("/api/v1/auth/google").header("Cookie", session)).body())
                .isEqualTo("{\"enabled\":true,\"linked\":true}");
        // Só a sessão nova existe, em nome do id do usuário e não do `sub`.
        assertThat(jdbc.sql("SELECT principal_name FROM spring_session").query(String.class).list())
                .containsExactly(jdbc.sql("SELECT id::text FROM users").query(String.class).single());
    }

    @Test
    void unlinkedAccountCannotEnterEvenWithTheOwnersEmail() throws Exception {
        HttpResponse<String> response = returnFromGoogle(null);

        assertThat(location(response)).isEqualTo(SITE + "/login?google=failed");
        assertNotLinked();
        assertThat(jdbc.sql("SELECT count(principal_name) FROM spring_session").query(Integer.class).single()).isZero();
    }

    @Test
    void linkingRequiresTheOwnersVerifiedEmail() throws Exception {
        google.emailVerified = false;
        assertThat(location(returnFromGoogle(ownerSession()))).isEqualTo(SITE + "/settings?google=failed");

        google.emailVerified = true;
        google.email = "outra@exemplo.test";
        assertThat(location(returnFromGoogle(ownerSession()))).isEqualTo(SITE + "/settings?google=failed");

        assertNotLinked();
    }

    @Test
    void linkingRequiresARecentLogin() throws Exception {
        String session = ownerSession();
        jdbc.sql("UPDATE spring_session SET creation_time = creation_time - 660000").update();

        HttpResponse<String> response = returnFromGoogle(session);

        assertThat(location(response)).isEqualTo(SITE + "/settings?google=failed");
        assertThat(me(session).statusCode()).isEqualTo(200);
        assertNotLinked();
    }

    @Test
    void linkingAgainReplacesTheAccount() throws Exception {
        returnFromGoogle(ownerSession());
        google.subject = "sub-novo";
        returnFromGoogle(ownerSession());

        assertThat(jdbc.sql("SELECT subject FROM auth_identities").query(String.class).list())
                .containsExactly("sub-novo");
    }

    @Test
    void forgedOrCancelledReturnsAreRefused() throws Exception {
        returnFromGoogle(ownerSession());
        String failed = SITE + "/login?google=failed";

        HttpResponse<String> start = startLogin(null);
        String session = cookie(start, SESSION);
        assertThat(location(callback("code=x&state=forjado", session))).isEqualTo(failed);

        start = startLogin(null);
        google.nonce = "de-outro-login";
        assertThat(location(callback("code=x&state=" + state(start), cookie(start, SESSION)))).isEqualTo(failed);

        start = startLogin(null);
        assertThat(location(callback("error=access_denied&state=" + state(start), cookie(start, SESSION))))
                .isEqualTo(failed);
    }

    @Test
    void idTokensNotIssuedByGoogleForThisClientAreRefused() throws Exception {
        returnFromGoogle(ownerSession());

        google.signingKey = FakeGoogle.newKey();
        assertLoginFails();
        google.recover();
        google.claims = token -> token.audience("outro-cliente");
        assertLoginFails();
        google.claims = token -> token.issuer("https://malicioso.exemplo.test");
        assertLoginFails();
        google.claims = token -> token.expirationTime(Date.from(Instant.now().minus(Duration.ofMinutes(5))));
        assertLoginFails();
    }

    /** Resposta copiada do Google de verdade para um cliente inexistente. */
    @Test
    void refusedClientCredentialsReturnToTheLogin() throws Exception {
        returnFromGoogle(ownerSession());
        google.tokenError = "{\"error\":\"invalid_client\",\"error_description\":\"The OAuth client was not found.\"}";

        assertLoginFails();
    }

    @Test
    void googleOutageNeitherSignsInNorEndsTheOpenSession() throws Exception {
        returnFromGoogle(ownerSession());
        google.unavailable = true;

        assertLoginFails();
        String session = ownerSession();
        assertThat(location(returnFromGoogle(session))).isEqualTo(SITE + "/settings?google=failed");
        assertThat(me(session).statusCode()).isEqualTo(200);
    }

    /** Sem limite de tempo, cada login preso ocuparia uma das 20 threads da API até o Google responder. */
    @Test
    @Timeout(20)
    void silentGoogleDoesNotHoldTheRequest() throws Exception {
        returnFromGoogle(ownerSession());
        google.silent = true;

        assertLoginFails();
    }

    @Test
    void redirectAddressDoesNotFollowTheHostOfTheRequest() throws Exception {
        HttpResponse<String> start = send(request("/oauth2/authorization/google")
                .header("X-Forwarded-Host", "malicioso.exemplo.test"));

        assertThat(parameter(start, "redirect_uri")).isEqualTo(SITE + "/login/oauth2/code/google");
    }

    /** Percorre o login até o retorno, com a conta configurada em {@link #google}. */
    private HttpResponse<String> returnFromGoogle(String session) throws Exception {
        HttpResponse<String> start = startLogin(session);
        google.nonce = parameter(start, "nonce");
        return callback("code=x&state=" + state(start), session == null ? cookie(start, SESSION) : session);
    }

    private HttpResponse<String> startLogin(String session) throws Exception {
        var request = request("/oauth2/authorization/google");
        return send(session == null ? request : request.header("Cookie", session));
    }

    private HttpResponse<String> callback(String query, String session) throws Exception {
        return send(request("/login/oauth2/code/google?" + query).header("Cookie", session));
    }

    private void assertLoginFails() throws Exception {
        jdbc.sql("DELETE FROM spring_session").update();
        assertThat(location(returnFromGoogle(null))).isEqualTo(SITE + "/login?google=failed");
        assertThat(jdbc.sql("SELECT count(principal_name) FROM spring_session").query(Integer.class).single()).isZero();
    }

    private void assertNotLinked() {
        assertThat(jdbc.sql("SELECT count(*) FROM auth_identities").query(Integer.class).single()).isZero();
    }

    /** O Spring codifica `=` no state; o valor é devolvido como veio. */
    private static String state(HttpResponse<String> start) {
        return UriComponentsBuilder.fromUri(URI.create(location(start))).build().getQueryParams().getFirst("state");
    }

    private static String parameter(HttpResponse<String> start, String name) {
        String value = UriComponentsBuilder.fromUri(URI.create(location(start))).build().getQueryParams().getFirst(name);
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private static String location(HttpResponse<String> response) {
        assertThat(response.statusCode()).isEqualTo(302);
        return response.headers().firstValue("Location").orElseThrow();
    }
}
