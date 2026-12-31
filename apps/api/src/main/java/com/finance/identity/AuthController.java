package com.finance.identity;

import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Semaphore;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
class AuthController {

    /** Cada cálculo Argon2 usa 19 MiB: sem este teto, logins simultâneos esgotariam os 512 MB do servidor. */
    private final Semaphore passwordChecks = new Semaphore(2);
    private final HttpSessionSecurityContextRepository securityContexts = new HttpSessionSecurityContextRepository();

    private final AuthenticationManager authenticationManager;
    private final LoginThrottle throttle;
    private final CookieCsrfTokenRepository csrfTokens;
    private final UserAccountRepository users;
    private final IdleTimeout idleTimeout;

    AuthController(AuthenticationManager authenticationManager, LoginThrottle throttle,
            CookieCsrfTokenRepository csrfTokens, UserAccountRepository users, IdleTimeout idleTimeout) {
        this.authenticationManager = authenticationManager;
        this.throttle = throttle;
        this.csrfTokens = csrfTokens;
        this.users = users;
        this.idleTimeout = idleTimeout;
    }

    /** O filtro CSRF grava o cookie XSRF-TOKEN; o corpo é vazio. */
    @GetMapping("/csrf")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void csrf() {
    }

    @PostMapping("/login")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Sessão criada")
    @ApiResponse(responseCode = "400", description = "Campos ausentes ou longos demais")
    @ApiResponse(responseCode = "429", description = "Muitas tentativas; ver Retry-After")
    void login(@Valid @RequestBody LoginRequest credentials, HttpServletRequest request, HttpServletResponse response) {
        String email = UserAccount.normalizeEmail(credentials.email());
        String origin = request.getRemoteAddr();
        throttle.registerAttempt(email, origin);
        Authentication authentication = authenticate(email, credentials.password());
        throttle.reset(email, origin);

        HttpSession previous = request.getSession(false);
        if (previous != null) {
            previous.invalidate();
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContexts.saveContext(context, request, response);
        HttpSession session = request.getSession();
        session.setMaxInactiveInterval(idleTimeout.minutes(authentication.getName()) * 60);
        String userAgent = Objects.requireNonNullElse(request.getHeader(HttpHeaders.USER_AGENT), "");
        session.setAttribute(SessionController.USER_AGENT, userAgent.substring(0, Math.min(255, userAgent.length())));
        csrfTokens.saveToken(csrfTokens.generateToken(request), request, response);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(HttpServletRequest request, HttpServletResponse response) {
        new SecurityContextLogoutHandler().logout(request, response, null);
    }

    @GetMapping("/me")
    CurrentUser me(Principal principal) {
        return users.findById(UUID.fromString(principal.getName()))
                .map(user -> new CurrentUser(user.getId(), user.getEmail()))
                .orElseThrow(() -> new InsufficientAuthenticationException("Conta inexistente"));
    }

    private Authentication authenticate(String email, String password) {
        passwordChecks.acquireUninterruptibly();
        try {
            return authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email, password));
        } finally {
            passwordChecks.release();
        }
    }

    record LoginRequest(@NotBlank @Size(max = 255) String email, @NotBlank @Size(max = 128) String password) {

        /** O Spring registra o corpo em DEBUG; a senha não pode aparecer. */
        @Override
        public String toString() {
            return "LoginRequest[***]";
        }
    }

    record CurrentUser(@NotNull UUID id, @NotNull String email) {
    }
}
