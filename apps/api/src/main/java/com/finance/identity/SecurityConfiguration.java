package com.finance.identity;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.converter.FormHttpMessageConverter;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.ObjectPostProcessor;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.LogoutConfigurer;
import org.springframework.security.config.annotation.web.configurers.RequestCacheConfigurer;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.endpoint.RestClientAuthorizationCodeTokenResponseClient;
import org.springframework.security.oauth2.client.http.OAuth2ErrorResponseErrorHandler;
import org.springframework.security.oauth2.client.web.OAuth2LoginAuthenticationFilter;
import org.springframework.security.oauth2.core.http.converter.OAuth2AccessTokenResponseHttpMessageConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.session.NullAuthenticatedSessionStrategy;
import org.springframework.security.web.context.NullSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.web.client.RestClient;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(IdentityProperties.class)
class SecurityConfiguration {

    static final Duration MAX_SESSION_AGE = Duration.ofHours(24);

    @Bean
    SecurityFilterChain api(HttpSecurity http, CookieCsrfTokenRepository csrfTokens,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver errors, ObjectProvider<GoogleLogin> googleLogin) {
        googleLogin.ifAvailable(google -> http.oauth2Login(oauth2 -> oauth2
                .loginPage("/login")
                .withObjectPostProcessor(leavingTheSessionToGoogleLogin())
                .successHandler(google)
                .failureHandler(google)));
        return http
                .addFilterBefore(endOldSessions(), SecurityContextHolderFilter.class)
                .authorizeHttpRequests(requests -> requests
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/actuator/health/**", "/api/v1/auth/csrf", "/api/v1/auth/login",
                                "/api/v1/auth/google", "/api/v1/auth/forgot-password",
                                "/api/v1/auth/reset-password").permitAll()
                        .anyRequest().authenticated())
                .csrf(csrf -> csrf.spa().csrfTokenRepository(csrfTokens))
                .requestCache(RequestCacheConfigurer::disable)
                .logout(LogoutConfigurer::disable)
                // Encaminha ao ApiExceptionHandler para responder Problem Details também nos filtros.
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint((request, response, ex) ->
                                errors.resolveException(request, response, null, ex))
                        .accessDeniedHandler((request, response, ex) ->
                                errors.resolveException(request, response, null, ex)))
                .build();
    }

    /**
     * O GoogleLogin decide se abre sessão, em nome do usuário do sistema. O filtro não pode gravar a identidade do Google
     * nem trocar o id da sessão: com a troca pendente, o `invalidate` do LoginSession não apaga a sessão antiga, que
     * seria reaproveitada. O ajuste é no filtro porque o Spring Security 7.2 sobrescreve o que o `oauth2Login` define.
     */
    private static ObjectPostProcessor<OAuth2LoginAuthenticationFilter> leavingTheSessionToGoogleLogin() {
        return new ObjectPostProcessor<>() {
            @Override
            public <O extends OAuth2LoginAuthenticationFilter> O postProcess(O filter) {
                filter.setSecurityContextRepository(new NullSecurityContextRepository());
                filter.setSessionAuthenticationStrategy(new NullAuthenticatedSessionStrategy());
                return filter;
            }
        };
    }

    /** O mesmo cliente que o Spring criaria, com tempo limite. */
    @Bean
    @Profile("google")
    OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> googleTokens() {
        RestClientAuthorizationCodeTokenResponseClient tokens = new RestClientAuthorizationCodeTokenResponseClient();
        tokens.setRestClient(RestClient.builder()
                .requestFactory(GoogleHttp.withTimeout())
                .configureMessageConverters(converters -> converters
                        .addCustomConverter(new FormHttpMessageConverter())
                        .addCustomConverter(new OAuth2AccessTokenResponseHttpMessageConverter()))
                .defaultStatusHandler(new OAuth2ErrorResponseErrorHandler())
                .build());
        return tokens;
    }

    /** O Spring Session só expira por inatividade; o login sempre cria uma sessão, então a idade conta desde ele. */
    private static Filter endOldSessions() {
        return (request, response, chain) -> {
            HttpSession session = ((HttpServletRequest) request).getSession(false);
            if (session != null
                    && session.getCreationTime() <= System.currentTimeMillis() - MAX_SESSION_AGE.toMillis()) {
                session.invalidate();
            }
            chain.doFilter(request, response);
        };
    }

    @Bean
    CookieCsrfTokenRepository csrfTokens(@Value("${server.servlet.session.cookie.secure}") boolean secure) {
        CookieCsrfTokenRepository tokens = CookieCsrfTokenRepository.withHttpOnlyFalse();
        tokens.setCookieCustomizer(cookie -> cookie.secure(secure).sameSite("Lax"));
        return tokens;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new Argon2PasswordEncoder(16, 32, 1, 19 * 1024, 2);
    }

    @Bean
    AuthenticationManager authenticationManager(UserAccountRepository users, PasswordEncoder passwords,
            IdentityProperties properties) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(
                email -> findAllowedUser(email, users, properties));
        provider.setPasswordEncoder(passwords);
        return new ProviderManager(provider);
    }

    private static UserDetails findAllowedUser(String email, UserAccountRepository users, IdentityProperties properties) {
        return users.findByEmail(email)
                .filter(user -> user.getEmail().equals(properties.allowedEmail()))
                .map(user -> new User(user.getId().toString(), user.getPasswordHash(), List.of()))
                .orElseThrow(() -> new UsernameNotFoundException("Conta não autorizada"));
    }
}
