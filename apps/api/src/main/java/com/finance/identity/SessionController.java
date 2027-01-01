package com.finance.identity;

import com.finance.shared.ApiException;
import com.finance.shared.Sha256;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.NotNull;
import java.security.Principal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth/sessions")
class SessionController {

    private final FindByIndexNameSessionRepository<? extends Session> sessions;

    SessionController(FindByIndexNameSessionRepository<? extends Session> sessions) {
        this.sessions = sessions;
    }

    @GetMapping
    List<OpenSession> list(Principal principal, HttpSession current) {
        Instant oldest = Instant.now().minus(SecurityConfiguration.MAX_SESSION_AGE);
        return sessions.findByPrincipalName(principal.getName()).values().stream()
                .filter(session -> !session.isExpired() && session.getCreationTime().isAfter(oldest))
                .sorted(Comparator.comparing((Session session) -> session.getLastAccessedTime()).reversed())
                .map(session -> new OpenSession(Sha256.hex(session.getId()), session.getCreationTime(),
                        session.getLastAccessedTime(), session.getAttribute(LoginSession.USER_AGENT),
                        session.getId().equals(current.getId())))
                .toList();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Sessão encerrada")
    @ApiResponse(responseCode = "404", description = "Sessão inexistente ou de outro usuário")
    void revoke(@PathVariable String id, Principal principal, HttpSession current) {
        if (!LoginSession.isRecent(current)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "REAUTHENTICATION_REQUIRED", "Confirme sua senha.");
        }
        String sessionId = sessions.findByPrincipalName(principal.getName()).keySet().stream()
                .filter(candidate -> Sha256.hex(candidate).equals(id))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Sessão não encontrada."));
        sessions.deleteById(sessionId);
    }

    /** `id` é o hash do id real, que dá acesso à sessão e por isso nunca sai da API. */
    record OpenSession(@NotNull String id, @NotNull Instant createdAt, @NotNull Instant lastAccessedAt,
            String userAgent, @NotNull boolean current) {
    }
}
