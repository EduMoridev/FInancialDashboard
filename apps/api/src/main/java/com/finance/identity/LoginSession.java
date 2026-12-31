package com.finance.identity;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.stereotype.Component;

/** Início de sessão comum a todas as formas de login. */
@Component
class LoginSession {

    static final String USER_AGENT = "userAgent";

    /** SECURITY.md exige reautenticação recente; um novo login recomeça a contagem. */
    private static final Duration RECENT = Duration.ofMinutes(10);

    private final HttpSessionSecurityContextRepository securityContexts = new HttpSessionSecurityContextRepository();
    private final CookieCsrfTokenRepository csrfTokens;
    private final IdleTimeout idleTimeout;

    LoginSession(CookieCsrfTokenRepository csrfTokens, IdleTimeout idleTimeout) {
        this.csrfTokens = csrfTokens;
        this.idleTimeout = idleTimeout;
    }

    /** Sempre cria uma sessão: o limite de 24 horas e a reautenticação contam da criação dela. */
    void start(String userId, HttpServletRequest request, HttpServletResponse response) {
        HttpSession previous = request.getSession(false);
        if (previous != null) {
            previous.invalidate();
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        // O nome do principal é o id do usuário, usado para validar propriedade em todos os módulos.
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(userId, null, List.of()));
        SecurityContextHolder.setContext(context);
        securityContexts.saveContext(context, request, response);
        HttpSession session = request.getSession();
        session.setMaxInactiveInterval(idleTimeout.minutes(userId) * 60);
        String userAgent = Objects.requireNonNullElse(request.getHeader(HttpHeaders.USER_AGENT), "");
        session.setAttribute(USER_AGENT, userAgent.substring(0, Math.min(255, userAgent.length())));
        csrfTokens.saveToken(csrfTokens.generateToken(request), request, response);
    }

    static boolean isRecent(HttpSession session) {
        return session.getCreationTime() >= System.currentTimeMillis() - RECENT.toMillis();
    }
}
