package com.finance.identity;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** MOCK do Google: assina id_tokens de verdade, com chave própria. Nenhum serviço externo é chamado. */
class FakeGoogle {

    static final String CLIENT_ID = "cliente-ficticio";

    private final HttpServer server;
    private final RSAKey key = newKey();

    /** Conta que "autoriza" o próximo login. */
    String subject;
    String email;
    boolean emailVerified;
    String nonce;

    /** Defeitos do próximo login; {@link #recover()} desfaz todos. */
    boolean unavailable;
    boolean silent;
    String tokenError;
    RSAKey signingKey = key;
    Consumer<JWTClaimsSet.Builder> claims = valid -> { };

    /** Última troca do código por token, como a aplicação a enviou. */
    String tokenRequest;
    String tokenAuthorization;

    private CountDownLatch silence = new CountDownLatch(1);

    FakeGoogle() {
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
        server.createContext("/token", this::exchangeCode);
        server.createContext("/jwks", exchange -> respond(exchange, 200, new JWKSet(key.toPublicJWK()).toString()));
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
    }

    void recover() {
        silence.countDown();
        silence = new CountDownLatch(1);
        unavailable = false;
        silent = false;
        tokenError = null;
        signingKey = key;
        claims = valid -> { };
    }

    static RSAKey newKey() {
        try {
            return new RSAKeyGenerator(2048).keyID("ficticia").generate();
        } catch (JOSEException ex) {
            throw new IllegalStateException(ex);
        }
    }

    String url(String path) {
        return "http://localhost:" + server.getAddress().getPort() + path;
    }

    private void exchangeCode(HttpExchange exchange) throws IOException {
        tokenRequest = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        tokenAuthorization = exchange.getRequestHeaders().getFirst("Authorization");
        if (silent) {
            awaitRecovery();
        }
        if (unavailable) {
            respond(exchange, 503, "Service Unavailable");
        } else if (tokenError != null) {
            respond(exchange, 401, tokenError);
        } else {
            respond(exchange, 200, """
                    {"access_token":"ficticio","token_type":"Bearer","expires_in":3600,"scope":"openid email","id_token":"%s"}
                    """.formatted(idToken()));
        }
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private void awaitRecovery() {
        try {
            silence.await();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    private String idToken() {
        Instant now = Instant.now();
        JWTClaimsSet.Builder content = new JWTClaimsSet.Builder().issuer("https://accounts.google.com")
                .audience(CLIENT_ID).subject(subject)
                .claim("email", email).claim("email_verified", emailVerified).claim("nonce", nonce)
                .issueTime(Date.from(now)).expirationTime(Date.from(now.plusSeconds(300)));
        claims.accept(content);
        SignedJWT token = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(),
                content.build());
        try {
            token.sign(new RSASSASigner(signingKey));
        } catch (JOSEException ex) {
            throw new IllegalStateException(ex);
        }
        return token.serialize();
    }
}
