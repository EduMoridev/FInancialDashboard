package com.finance.identity;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Component;

/**
 * Retorno do Google, já com state, nonce e assinatura validados. Com sessão aberta, vincula a conta; sem sessão, entra
 * se a conta já estiver vinculada. Nunca vincula durante o login: o SECURITY.md exige prova de identidade.
 */
@Component
@Profile("google")
class GoogleLogin implements AuthenticationSuccessHandler, AuthenticationFailureHandler {

    private static final Logger log = LoggerFactory.getLogger(GoogleLogin.class);

    private final HttpSessionSecurityContextRepository securityContexts = new HttpSessionSecurityContextRepository();
    private final GoogleIdentities identities;
    private final LoginSession loginSession;
    private final IdentityProperties properties;
    private final String publicUrl;

    GoogleLogin(GoogleIdentities identities, LoginSession loginSession, IdentityProperties properties,
            @Value("${app.public-url}") String publicUrl) {
        this.identities = identities;
        this.loginSession = loginSession;
        this.properties = properties;
        this.publicUrl = publicUrl;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) throws IOException {
        OidcUser google = (OidcUser) authentication.getPrincipal();
        Authentication owner = signedIn(request);
        if (owner != null) {
            boolean linked = canLink(google, request);
            if (linked) {
                identities.link(owner.getName(), google.getSubject(), UserAccount.normalizeEmail(google.getEmail()));
            }
            response.sendRedirect(publicUrl + "/settings?google=" + (linked ? "linked" : "failed"));
            return;
        }
        Optional<String> userId = identities.findAllowedUser(google.getSubject());
        if (userId.isPresent()) {
            loginSession.start(userId.get(), request, response);
            response.sendRedirect(publicUrl + "/");
        } else {
            response.sendRedirect(publicUrl + "/login?google=failed");
        }
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException exception) throws IOException {
        log.warn("Login com Google recusado: {}", exception.getMessage());
        response.sendRedirect(publicUrl + (signedIn(request) == null ? "/login" : "/settings") + "?google=failed");
    }

    private boolean canLink(OidcUser google, HttpServletRequest request) {
        return LoginSession.isRecent(request.getSession())
                && Boolean.TRUE.equals(google.getEmailVerified())
                && google.getEmail() != null
                && UserAccount.normalizeEmail(google.getEmail()).equals(properties.allowedEmail());
    }

    /** Lê da sessão: neste ponto o contexto da requisição já é o do Google. */
    private Authentication signedIn(HttpServletRequest request) {
        return securityContexts.loadDeferredContext(request).get().getAuthentication();
    }
}
