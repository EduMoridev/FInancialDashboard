package com.finance.ledger;

import com.finance.ledger.Posting.Side;
import com.finance.shared.Money;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Lançamento a gravar, sempre equilibrado (FIN-001).
 *
 * @param sourceType tipo do registro de negócio que o originou, identificado por {@code sourceId}
 * @param memo opcional
 */
public record JournalEntry(LocalDate date, String sourceType, UUID sourceId, String memo, List<Posting> postings) {

    public JournalEntry {
        postings = List.copyOf(postings);
        // Os valores são positivos: um total igual e diferente de zero implica ao menos um posting de cada lado.
        if (postings.isEmpty() || !total(postings, Side.DEBIT).equals(total(postings, Side.CREDIT))) {
            throw new IllegalArgumentException("Lançamento vazio ou desequilibrado");
        }
    }

    private static Money total(List<Posting> postings, Side side) {
        return postings.stream().filter(posting -> posting.side() == side).map(Posting::amount)
                .reduce(Money.brl("0"), Money::plus);
    }
}
