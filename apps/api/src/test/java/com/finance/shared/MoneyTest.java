package com.finance.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.Currency;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MoneyTest {

    @ParameterizedTest
    @CsvSource({"BRL, 10, 10.00", "BRL, 10.50000000, 10.50", "JPY, 10.00, 10", "KWD, 1.5, 1.500"})
    void keepsTheScaleOfTheCurrency(String currency, String value, String expected) {
        assertThat(money(value, currency).value()).isEqualTo(new BigDecimal(expected));
    }

    @ParameterizedTest
    @CsvSource({"BRL, 0.001", "JPY, 0.5", "KWD, 0.0001"})
    void refusesToRound(String currency, String value) {
        assertThatThrownBy(() -> money(value, currency)).isInstanceOf(ArithmeticException.class);
    }

    @Test
    void addsExactlyAndOnlyInTheSameCurrency() {
        assertThat(Money.brl("0.10").plus(Money.brl("0.20"))).isEqualTo(Money.brl("0.30"));
        assertThatIllegalArgumentException().isThrownBy(() -> Money.brl("1").plus(money("1", "USD")));
    }

    @Test
    void refusesValuesThatDoNotFitTheDatabase() {
        assertThat(Money.brl("9999999999999999.99").isPositive()).isTrue();
        assertThatIllegalArgumentException().isThrownBy(() -> Money.brl("10000000000000000"));
    }

    @Test
    void refusesCurrenciesWithoutAMinorUnit() {
        assertThatIllegalArgumentException().isThrownBy(() -> money("1", "XAU"));
    }

    private static Money money(String value, String currency) {
        return new Money(new BigDecimal(value), Currency.getInstance(currency));
    }
}
