package com.finance.identity;

import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.crypto.password.PasswordEncoder;

class OwnerBootstrapTest {

    private final UserAccountRepository users = mock();
    private final PasswordEncoder passwords = mock();

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "curta-12345")
    void refusesToStartWithoutAnAcceptableInitialPassword(String password) {
        assertThatIllegalStateException().isThrownBy(() -> bootstrap(password).run(null))
                .withMessageContaining("APP_INITIAL_PASSWORD");
        verify(users, never()).save(any());
    }

    @Test
    void ignoresTheInitialPasswordWhenTheAccountExists() {
        when(users.existsByEmail("dono@exemplo.test")).thenReturn(true);

        bootstrap(null).run(null);

        verify(users, never()).save(any());
    }

    private OwnerBootstrap bootstrap(String password) {
        return new OwnerBootstrap(users, passwords, new IdentityProperties(" Dono@Exemplo.test ", password));
    }
}
