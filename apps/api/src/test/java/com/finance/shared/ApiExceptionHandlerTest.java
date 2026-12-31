package com.finance.shared;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;

class ApiExceptionHandlerTest {

    @Test
    void unexpectedFailuresDoNotExposeTheirCause() {
        ProblemDetail problem = new ApiExceptionHandler().unexpected(new IllegalStateException("detalhe interno"));

        assertThat(problem.getStatus()).isEqualTo(500);
        assertThat(problem.getProperties()).containsEntry("code", "INTERNAL_ERROR");
        assertThat(problem.toString()).doesNotContain("detalhe interno");
    }
}
