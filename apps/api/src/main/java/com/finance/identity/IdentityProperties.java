package com.finance.identity;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app")
record IdentityProperties(String allowedEmail, String initialPassword) {

    IdentityProperties {
        if (allowedEmail == null || allowedEmail.isBlank()) {
            throw new IllegalStateException("APP_ALLOWED_EMAIL é obrigatório.");
        }
        allowedEmail = UserAccount.normalizeEmail(allowedEmail);
    }
}
