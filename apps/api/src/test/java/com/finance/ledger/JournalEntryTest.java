package com.finance.ledger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.finance.shared.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Currency;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class JournalEntryTest {

    private static final UUID BANK = UUID.randomUUID();
    private static final UUID EQUITY = UUID.randomUUID();

    @Test
    void needsBothSides() {
        assertRefused(List.of());
        assertRefused(List.of(Posting.debit(BANK, Money.brl("1"))));
        assertRefused(List.of(Posting.debit(BANK, Money.brl("1")), Posting.debit(EQUITY, Money.brl("1"))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1"})
    void postingsArePositive(String value) {
        assertThatIllegalArgumentException().isThrownBy(() -> Posting.credit(BANK, Money.brl(value)));
    }

    @Test
    void otherCurrenciesWaitForTheExchangePolicy() {
        Money dollars = new Money(BigDecimal.TEN, Currency.getInstance("USD"));
        assertThatIllegalArgumentException().isThrownBy(() -> Posting.debit(BANK, dollars)).withMessageContaining("P-04");
    }

    /** Propriedade: qualquer divisão do mesmo total é aceita, e um centavo a mais em um posting é recusado. */
    @Test
    void acceptsExactlyTheBalancedEntries() {
        Random random = new Random(20261231);
        for (int run = 0; run < 1_000; run++) {
            int cents = random.nextInt(20, 100_000_000);
            List<Posting> postings = new ArrayList<>();
            split(cents, random).forEach(part -> postings.add(Posting.debit(BANK, part)));
            split(cents, random).forEach(part -> postings.add(Posting.credit(EQUITY, part)));
            Collections.shuffle(postings, random);

            assertThat(entry(postings).postings()).hasSameSizeAs(postings);

            int changed = random.nextInt(postings.size());
            Posting posting = postings.get(changed);
            postings.set(changed, new Posting(posting.accountId(), posting.side(), posting.amount().plus(Money.brl("0.01"))));
            assertRefused(postings);
        }
    }

    /** De 1 a 10 partes positivas que somam o total. */
    private static List<Money> split(int cents, Random random) {
        List<Money> parts = new ArrayList<>();
        for (int missing = random.nextInt(10); missing > 0 && cents > missing; missing--) {
            int part = random.nextInt(1, cents - missing + 1);
            parts.add(new Money(BigDecimal.valueOf(part, 2), Money.BRL));
            cents -= part;
        }
        parts.add(new Money(BigDecimal.valueOf(cents, 2), Money.BRL));
        return parts;
    }

    private static void assertRefused(List<Posting> postings) {
        assertThatIllegalArgumentException().isThrownBy(() -> entry(postings));
    }

    private static JournalEntry entry(List<Posting> postings) {
        return new JournalEntry(LocalDate.of(2026, 12, 31), "TEST", UUID.randomUUID(), null, postings);
    }
}
