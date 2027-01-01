package com.finance.shared;

import jakarta.validation.constraints.NotNull;

/** Valor na API: texto decimal, para o navegador não o converter em ponto flutuante. */
public record MoneyResponse(@NotNull String value, @NotNull String currency) {

    public static MoneyResponse of(Money money) {
        return new MoneyResponse(money.value().toPlainString(), money.currency().getCurrencyCode());
    }
}
