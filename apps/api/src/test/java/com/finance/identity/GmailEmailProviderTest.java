package com.finance.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withForbiddenRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.util.CollectionUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/** O Google é simulado pelo MockRestServiceServer: nenhum e-mail é enviado. */
class GmailEmailProviderTest {

    /** Mais de 76 bytes, para o base64 quebrar em várias linhas como no e-mail de verdade. */
    private static final String TEXT = "Olá, abra o link em até 15 minutos. ".repeat(5);

    private final RestClient.Builder http = RestClient.builder();
    private final MockRestServiceServer google = MockRestServiceServer.bindTo(http).build();
    private final GmailEmailProvider gmail = new GmailEmailProvider(http, "cliente", "segredo", "renovacao",
            "https://token.exemplo.test", "https://envio.exemplo.test");

    @Test
    void exchangesTheRefreshTokenAndSendsAReadableMessage() {
        google.expect(requestTo("https://token.exemplo.test"))
                .andExpect(content().formData(CollectionUtils.toMultiValueMap(Map.of(
                        "grant_type", List.of("refresh_token"), "client_id", List.of("cliente"),
                        "client_secret", List.of("segredo"), "refresh_token", List.of("renovacao")))))
                .andRespond(withSuccess("{\"access_token\":\"acesso\",\"expires_in\":3599}", MediaType.APPLICATION_JSON));
        google.expect(requestTo("https://envio.exemplo.test"))
                .andExpect(header("Authorization", "Bearer acesso"))
                .andExpect(request -> {
                    String json = ((MockClientHttpRequest) request).getBodyAsString();
                    String raw = json.replaceAll(".*\"raw\":\"([^\"]+)\".*", "$1");
                    String[] message = new String(Base64.getUrlDecoder().decode(raw), StandardCharsets.UTF_8)
                            .split("\r\n\r\n", 2);
                    assertThat(message[0]).contains("To: dono@exemplo.test\r\n",
                            "Subject: =?UTF-8?B?" + Base64.getEncoder().encodeToString("Redefinição".getBytes(
                                    StandardCharsets.UTF_8)) + "?=\r\n");
                    assertThat(new String(Base64.getMimeDecoder().decode(message[1]), StandardCharsets.UTF_8))
                            .isEqualTo(TEXT);
                    // Toda quebra é CRLF: servidores podem recusar outras formas.
                    assertThat(message[1].replace("\r\n", "")).doesNotContain("\r", "\n");
                })
                .andRespond(withSuccess("{\"id\":\"1\"}", MediaType.APPLICATION_JSON));

        gmail.send("dono@exemplo.test", "Redefinição", TEXT);

        google.verify();
    }

    @Test
    void reportsAnExpiredRefreshToken() {
        google.expect(requestTo("https://token.exemplo.test"))
                .andRespond(withBadRequest().body("{\"error\":\"invalid_grant\"}").contentType(MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> gmail.send("dono@exemplo.test", "Assunto", "Texto"))
                .isInstanceOf(HttpClientErrorException.class).hasMessageContaining("invalid_grant");
    }

    @Test
    void reportsARefusedMessage() {
        google.expect(requestTo("https://token.exemplo.test"))
                .andRespond(withSuccess("{\"access_token\":\"acesso\"}", MediaType.APPLICATION_JSON));
        google.expect(requestTo("https://envio.exemplo.test"))
                .andRespond(withForbiddenRequest().body("insufficientPermissions"));

        assertThatThrownBy(() -> gmail.send("dono@exemplo.test", "Assunto", "Texto"))
                .isInstanceOf(HttpClientErrorException.class).hasMessageContaining("insufficientPermissions");
    }
}
