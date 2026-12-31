package com.finance;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

/** Grava o contrato versionado; o CI falha se o arquivo gerado diferir do que está no commit. */
@IntegrationTest
class OpenApiContractIT {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void writesTheContract() throws Exception {
        String contract = mockMvc.perform(get("/v3/api-docs").with(user("teste")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        Path file = Path.of("../../contracts/openapi/finance-api.json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, contract.replace("\r\n", "\n") + "\n");
    }
}
