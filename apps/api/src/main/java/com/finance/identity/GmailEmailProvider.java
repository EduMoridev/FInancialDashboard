package com.finance.identity;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/** Gmail por HTTPS: o plano gratuito do Render bloqueia SMTP. O token só tem o escopo `gmail.send`. */
@Component
@Profile("gmail")
class GmailEmailProvider implements EmailProvider {

    private final RestClient http;
    private final MultiValueMap<String, String> refresh = new LinkedMultiValueMap<>();
    private final String tokenUri;
    private final String sendUri;

    @Autowired
    GmailEmailProvider(@Value("${app.gmail.client-id}") String clientId,
            @Value("${app.gmail.client-secret}") String clientSecret,
            @Value("${app.gmail.refresh-token}") String refreshToken,
            @Value("${app.gmail.token-uri}") String tokenUri, @Value("${app.gmail.send-uri}") String sendUri) {
        this(RestClient.builder().requestFactory(withTimeout()), clientId, clientSecret, refreshToken, tokenUri, sendUri);
    }

    GmailEmailProvider(RestClient.Builder http, String clientId, String clientSecret, String refreshToken,
            String tokenUri, String sendUri) {
        this.http = http.build();
        this.tokenUri = tokenUri;
        this.sendUri = sendUri;
        refresh.set("grant_type", "refresh_token");
        refresh.set("client_id", clientId);
        refresh.set("client_secret", clientSecret);
        refresh.set("refresh_token", refreshToken);
    }

    @Override
    public void send(String to, String subject, String text) {
        AccessToken token = http.post().uri(tokenUri).contentType(MediaType.APPLICATION_FORM_URLENCODED).body(refresh)
                .retrieve().body(AccessToken.class);
        http.post().uri(sendUri).headers(headers -> headers.setBearerAuth(token.value()))
                .contentType(MediaType.APPLICATION_JSON).body(Map.of("raw", mime(to, subject, text)))
                .retrieve().toBodilessEntity();
    }

    private static String mime(String to, String subject, String text) {
        String message = """
                To: %s
                Subject: =?UTF-8?B?%s?=
                MIME-Version: 1.0
                Content-Type: text/plain; charset=UTF-8
                Content-Transfer-Encoding: base64

                %s
                """.formatted(to, Base64.getEncoder().encodeToString(utf8(subject)),
                        Base64.getMimeEncoder(76, utf8("\n")).encodeToString(utf8(text))).replace("\n", "\r\n");
        return Base64.getUrlEncoder().encodeToString(utf8(message));
    }

    private static byte[] utf8(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    private static JdkClientHttpRequestFactory withTimeout() {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(Duration.ofSeconds(15));
        return factory;
    }

    private record AccessToken(@JsonProperty("access_token") String value) {
    }
}
