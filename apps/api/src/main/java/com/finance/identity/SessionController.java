package com.finance.identity;

import com.finance.shared.ApiException;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.NotNull;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.Principal;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HexFormat;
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

    static final String USER_AGENT = "userAgent";

    /** SECURITY.md exige reautenticação recente; um novo login recomeça a contagem. */
    private static final Duration RECENT_LOGIN = Duration.ofMinutes(10);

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
                .map(session -> new OpenSession(publicId(session.getId()), session.getCreationTime(),
                        session.getLastAccessedTime(), session.getAttribute(USER_AGENT),
                        session.getId().equals(current.getId())))
                .toList();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Sessão encerrada")
    @ApiResponse(responseCode = "404", description = "Sessão inexistente ou de outro usuário")
    void revoke(@PathVariable String id, Principal principal, HttpSession current) {
        if (Instant.ofEpochMilli(current.getCreationTime()).isBefore(Instant.now().minus(RECENT_LOGIN))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "REAUTHENTICATION_REQUIRED", "Confirme sua senha.");
        }
        String sessionId = sessions.findByPrincipalName(principal.getName()).keySet().stream()
                .filter(candidate -> publicId(candidate).equals(id))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Sessão não encontrada."));
        sessions.deleteById(sessionId);
    }

    /** O id real dá acesso à sessão, então só o seu hash sai da API. */
    static String publicId(String sessionId) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(sessionId.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    record OpenSession(@NotNull String id, @NotNull Instant createdAt, @NotNull Instant lastAccessedAt,
            String userAgent, @NotNull boolean current) {
    }
}
