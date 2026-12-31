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
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.function.Supplier;

/** MOCK do Google: assina id_tokens de verdade, com chave própria. Nenhum serviço externo é chamado. */
class FakeGoogle {

    static final String CLIENT_ID = "cliente-ficticio";

    private final HttpServer server;
    private final RSAKey key;

    /** Conta que "autoriza" o próximo login. */
    String subject;
    String email;
    boolean emailVerified;
    String nonce;

    FakeGoogle() {
        try {
            key = new RSAKeyGenerator(2048).keyID("ficticia").generate();
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (JOSEException | IOException ex) {
            throw new IllegalStateException(ex);
        }
        respond("/token", () -> """
                {"access_token":"ficticio","token_type":"Bearer","expires_in":3600,"scope":"openid email","id_token":"%s"}
                """.formatted(idToken()));
        respond("/jwks", () -> new JWKSet(key.toPublicJWK()).toString());
        respond("/userinfo", () -> "{\"sub\":\"%s\",\"email\":\"%s\",\"email_verified\":%s}"
                .formatted(subject, email, emailVerified));
        server.start();
    }

    String url(String path) {
        return "http://localhost:" + server.getAddress().getPort() + path;
    }

    private void respond(String path, Supplier<String> body) {
        server.createContext(path, exchange -> {
            byte[] bytes = body.get().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
    }

    private String idToken() {
        Instant now = Instant.now();
        SignedJWT token = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(),
                new JWTClaimsSet.Builder().issuer("https://accounts.google.com").audience(CLIENT_ID).subject(subject)
                        .claim("email", email).claim("email_verified", emailVerified).claim("nonce", nonce)
                        .issueTime(Date.from(now)).expirationTime(Date.from(now.plusSeconds(300))).build());
        try {
            token.sign(new RSASSASigner(key));
        } catch (JOSEException ex) {
            throw new IllegalStateException(ex);
        }
        return token.serialize();
    }
}
