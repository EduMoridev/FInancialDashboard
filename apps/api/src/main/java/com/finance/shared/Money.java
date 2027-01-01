package com.finance.shared;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;

/** Valor exato na escala da moeda. Nunca arredonda: quem converte ou divide escolhe o arredondamento. */
public record Money(BigDecimal value, Currency currency) {

    public static final Currency BRL = Currency.getInstance("BRL");

    /** NUMERIC(24,8) no banco. */
    private static final int MAX_INTEGER_DIGITS = 16;

    public Money {
        int scale = currency.getDefaultFractionDigits();
        if (scale < 0) {
            throw new IllegalArgumentException("Moeda sem unidade mínima: " + currency);
        }
        value = value.setScale(scale, RoundingMode.UNNECESSARY);
        if (value.precision() - scale > MAX_INTEGER_DIGITS) {
            throw new IllegalArgumentException("Valor acima do limite de " + MAX_INTEGER_DIGITS + " dígitos inteiros");
        }
    }

    public static Money brl(String value) {
        return new Money(new BigDecimal(value), BRL);
    }

    public Money plus(Money other) {
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException("Moedas diferentes: " + currency + " e " + other.currency);
        }
        return new Money(value.add(other.value), currency);
    }

    public boolean isPositive() {
        return value.signum() > 0;
    }
}
