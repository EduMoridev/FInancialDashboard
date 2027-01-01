package com.finance.ledger;

import com.finance.shared.Money;
import java.util.UUID;

/** Um lado de um lançamento. Por ora só em BRL: outra moeda depende da política de câmbio (P-04). */
public record Posting(UUID accountId, Side side, Money amount) {

    public enum Side {
        DEBIT, CREDIT
    }

    public Posting {
        if (!amount.currency().equals(Money.BRL)) {
            throw new IllegalArgumentException("Posting em " + amount.currency() + " depende da política de câmbio (P-04)");
        }
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("Posting deve ser positivo; o sinal é dado pelo lado");
        }
    }

    public static Posting debit(UUID accountId, Money amount) {
        return new Posting(accountId, Side.DEBIT, amount);
    }

    public static Posting credit(UUID accountId, Money amount) {
        return new Posting(accountId, Side.CREDIT, amount);
    }
}
