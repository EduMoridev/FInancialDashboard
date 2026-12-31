package com.finance.identity;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Cria a única conta autorizada na primeira inicialização; não existe cadastro público. */
@Component
class OwnerBootstrap implements ApplicationRunner {

    private final UserAccountRepository users;
    private final PasswordEncoder passwords;
    private final IdentityProperties properties;

    OwnerBootstrap(UserAccountRepository users, PasswordEncoder passwords, IdentityProperties properties) {
        this.users = users;
        this.passwords = passwords;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (users.existsByEmail(properties.allowedEmail())) {
            return;
        }
        String password = properties.initialPassword();
        if (password == null || password.length() < 12 || password.length() > 128) {
            throw new IllegalStateException(
                    "APP_INITIAL_PASSWORD deve ter de 12 a 128 caracteres para criar a conta de APP_ALLOWED_EMAIL.");
        }
        users.save(new UserAccount(properties.allowedEmail(), passwords.encode(password)));
    }
}
