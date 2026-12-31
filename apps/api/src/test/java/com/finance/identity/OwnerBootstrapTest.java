package com.finance.identity;

import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.crypto.password.PasswordEncoder;

class OwnerBootstrapTest {

    private static final String OWNER = "dono@exemplo.test";

    private final UserAccountRepository users = mock();
    private final PasswordEncoder passwords = mock();

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "curta-12345")
    void refusesToCreateTheAccountWithoutAnAcceptablePassword(String password) {
        assertRefused(password);
    }

    @Test
    void refusesToResetToAShortPassword() {
        when(users.findByEmail(OWNER)).thenReturn(Optional.of(new UserAccount(OWNER, "hash")));

        assertRefused("curta-12345");
    }

    @Test
    void keepsTheExistingAccountWhenNoPasswordIsProvided() {
        when(users.findByEmail(OWNER)).thenReturn(Optional.of(new UserAccount(OWNER, "hash")));

        bootstrap("").run(null);

        verify(users, never()).save(any());
    }

    private void assertRefused(String password) {
        assertThatIllegalStateException().isThrownBy(() -> bootstrap(password).run(null))
                .withMessageContaining("APP_INITIAL_PASSWORD");
        verify(users, never()).save(any());
    }

    private OwnerBootstrap bootstrap(String password) {
        return new OwnerBootstrap(users, passwords, mock(), new IdentityProperties(" Dono@Exemplo.test ", password));
    }
}
