package com.finance.ledger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.finance.IntegrationTest;
import com.finance.shared.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * As garantias do banco só são conferidas no commit: cada operação usa uma transação de verdade. Como o ledger não pode
 * ser limpo, cada teste cria o próprio usuário fictício.
 */
@IntegrationTest
class LedgerIT {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 31);

    @Autowired
    private Ledger ledger;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private TransactionTemplate transaction;

    private UUID owner;
    private UUID bank;
    private UUID equity;

    @BeforeEach
    void startWithANewOwner() {
        owner = newOwner();
        bank = openAccount(owner, "BANK", LedgerAccountType.ASSET);
        equity = openAccount(owner, "OPENING", LedgerAccountType.EQUITY);
    }

    @Test
    void postsABalancedEntry() {
        UUID entry = post(owner, bank, equity, "500.00");

        assertThat(balance(bank)).isEqualByComparingTo("500.00");
        assertThat(balance(equity)).isEqualByComparingTo("-500.00");
        assertThat(jdbc.sql("SELECT source_type FROM journal_entries WHERE id = ?").param(entry).query(String.class)
                .single()).isEqualTo("TEST");
    }

    @Test
    void onlyWorksInsideTheTransactionOfTheOperation() {
        assertThatThrownBy(() -> ledger.post(owner, entry(bank, equity, "1")))
                .isInstanceOf(IllegalTransactionStateException.class);

        assertThatThrownBy(() -> transaction.execute(status -> {
            ledger.post(owner, entry(bank, equity, "1"));
            throw new IllegalStateException("falha depois do lançamento");
        })).hasMessage("falha depois do lançamento");
        assertNothingPosted();
    }

    @Test
    void refusesAccountsOfAnotherOwner() {
        UUID other = newOwner();
        UUID foreign = openAccount(other, "BANK", LedgerAccountType.ASSET);

        assertThatThrownBy(() -> post(owner, foreign, equity, "1")).isInstanceOf(DataIntegrityViolationException.class);
        assertNothingPosted();
    }

    @Test
    void refusesAccountsInAnotherCurrency() {
        UUID yen = transaction.execute(status -> ledger.openAccount(owner, "YEN", "Fictícia", LedgerAccountType.ASSET,
                Currency.getInstance("JPY")));

        assertThatThrownBy(() -> post(owner, yen, equity, "1")).isInstanceOf(DataIntegrityViolationException.class);
        assertNothingPosted();
    }

    /** SQL direto, sem passar pela aplicação: a última garantia é do banco. */
    @Test
    void databaseRefusesEmptyAndUnbalancedEntries() {
        assertRefused(() -> insertEntry(UUID.randomUUID()), "desequilibrado");
        assertRefused(() -> {
            UUID entry = insertEntry(UUID.randomUUID());
            insertPosting(entry, bank, "DEBIT", "10.00");
            insertPosting(entry, equity, "CREDIT", "9.99");
            return entry;
        }, "desequilibrado");
        assertNothingPosted();
    }

    @Test
    void databaseRefusesPostingsAfterTheEntryIsClosed() {
        UUID entry = post(owner, bank, equity, "1");

        assertRefused(() -> {
            insertPosting(entry, bank, "DEBIT", "5");
            insertPosting(entry, equity, "CREDIT", "5");
            return entry;
        }, "encerrado");
        assertThat(postings(entry)).isEqualTo(2);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "UPDATE journal_entries SET memo = 'x'", "DELETE FROM journal_entries", "TRUNCATE journal_entries CASCADE",
            "UPDATE ledger_postings SET amount = 1", "DELETE FROM ledger_postings", "TRUNCATE ledger_postings"})
    void databaseRefusesToChangeTheLedger(String statement) {
        UUID entry = post(owner, bank, equity, "1");

        assertRefused(() -> jdbc.sql(statement).update(), "imutável");
        assertThat(postings(entry)).isEqualTo(2);
    }

    private void assertRefused(Supplier<?> operation, String message) {
        assertThatThrownBy(() -> transaction.execute(status -> operation.get()))
                .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining(message);
    }

    private void assertNothingPosted() {
        assertThat(jdbc.sql("SELECT count(*) FROM journal_entries WHERE user_id = ?").param(owner).query(Integer.class)
                .single()).isZero();
    }

    private UUID newOwner() {
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO users VALUES (?, ?, 'x', now(), now(), 0)").params(id, id + "@exemplo.test").update();
        return id;
    }

    private UUID openAccount(UUID user, String code, LedgerAccountType type) {
        return transaction.execute(status -> ledger.openAccount(user, code, "Conta fictícia", type, Money.BRL));
    }

    private UUID post(UUID user, UUID debit, UUID credit, String value) {
        return transaction.execute(status -> ledger.post(user, entry(debit, credit, value)));
    }

    private static JournalEntry entry(UUID debit, UUID credit, String value) {
        return new JournalEntry(TODAY, "TEST", UUID.randomUUID(), null,
                List.of(Posting.debit(debit, Money.brl(value)), Posting.credit(credit, Money.brl(value))));
    }

    private UUID insertEntry(UUID id) {
        jdbc.sql("""
                INSERT INTO journal_entries (id, user_id, business_date, source_type, source_id)
                VALUES (?, ?, ?, 'TEST', ?)
                """).params(id, owner, TODAY, id).update();
        return id;
    }

    private void insertPosting(UUID entry, UUID account, String side, String value) {
        BigDecimal amount = new BigDecimal(value);
        jdbc.sql("""
                INSERT INTO ledger_postings
                    (user_id, journal_entry_id, ledger_account_id, side, amount, currency_code, amount_brl)
                VALUES (?, ?, ?, ?, ?, 'BRL', ?)
                """).params(owner, entry, account, side, amount, amount).update();
    }

    private int postings(UUID entry) {
        return jdbc.sql("SELECT count(*) FROM ledger_postings WHERE journal_entry_id = ?").param(entry)
                .query(Integer.class).single();
    }

    /** Débitos menos créditos. */
    private BigDecimal balance(UUID account) {
        return jdbc.sql("""
                SELECT coalesce(sum(CASE side WHEN 'DEBIT' THEN amount ELSE -amount END), 0)
                FROM ledger_postings WHERE ledger_account_id = ?
                """).param(account).query(BigDecimal.class).single();
    }
}
