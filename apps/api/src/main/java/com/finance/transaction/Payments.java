package com.finance.transaction;

import com.finance.account.Accounts;
import com.finance.account.Accounts.PaymentAccount;
import com.finance.category.Categories;
import com.finance.category.CategoryType;
import com.finance.ledger.JournalEntry;
import com.finance.ledger.Ledger;
import com.finance.ledger.LedgerAccountType;
import com.finance.ledger.Posting;
import com.finance.shared.ApiException;
import com.finance.shared.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Pagamentos e os lançamentos deles no ledger. Quem chama já travou a transação e conferiu o valor. */
@Service
@Transactional(propagation = Propagation.MANDATORY)
class Payments {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    private final JdbcClient jdbc;
    private final Ledger ledger;
    private final Accounts accounts;
    private final Categories categories;

    Payments(JdbcClient jdbc, Ledger ledger, Accounts accounts, Categories categories) {
        this.jdbc = jdbc;
        this.ledger = ledger;
        this.accounts = accounts;
        this.categories = categories;
    }

    UUID transactionOf(UUID userId, UUID id) {
        return jdbc.sql("SELECT transaction_id FROM payments WHERE user_id = ? AND id = ?").params(userId, id)
                .query(UUID.class).optional().orElseThrow(
                        () -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Pagamento não encontrado."));
    }

    List<Payment> active(UUID transactionId) {
        return list(transactionId).stream().filter(payment -> !payment.reversed()).toList();
    }

    /** Todos, inclusive os estornados. */
    List<Payment> list(UUID transactionId) {
        return jdbc.sql("""
                SELECT id, account_id, journal_entry_id, amount, payment_date, reversed_at IS NOT NULL AS reversed
                FROM payments WHERE transaction_id = ? ORDER BY payment_date, created_at, id
                """).params(transactionId).query(Payment.class).list();
    }

    UUID pay(Target target, UUID accountId, BigDecimal amount, LocalDate date) {
        UUID id = UUID.randomUUID();
        PaymentAccount account = accounts.lockForPayment(target.userId(), List.of(accountId)).get(accountId);
        UUID entry = post(target, account, id, amount, date);
        jdbc.sql("""
                INSERT INTO payments
                    (id, user_id, transaction_id, account_id, journal_entry_id, amount, currency_code, payment_date)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """).params(id, target.userId(), target.transactionId(), accountId, entry, amount,
                        Money.BRL.getCurrencyCode(), date).update();
        return id;
    }

    /** Estorna o lançamento de cada pagamento, na data dele, e grava no lugar o que o pagamento passa a ser. */
    void replace(Target target, List<Payment> before, UnaryOperator<Payment> change) {
        List<Payment> after = before.stream().map(change).toList();
        Map<UUID, PaymentAccount> locked = accounts.lockForPayment(target.userId(),
                Stream.concat(before.stream(), after.stream()).map(Payment::accountId).collect(Collectors.toSet()));
        for (int i = 0; i < before.size(); i++) {
            Payment payment = after.get(i);
            ledger.reverse(target.userId(), payment.journalEntryId(), before.get(i).paymentDate());
            UUID entry = post(target, locked.get(payment.accountId()), payment.id(), payment.amount(),
                    payment.paymentDate());
            jdbc.sql("""
                    UPDATE payments SET account_id = ?, amount = ?, payment_date = ?, journal_entry_id = ?,
                        updated_at = now()
                    WHERE id = ?
                    """).params(payment.accountId(), payment.amount(), payment.paymentDate(), entry, payment.id())
                    .update();
        }
    }

    void reverse(UUID userId, Payment payment) {
        accounts.lockForPayment(userId, List.of(payment.accountId()));
        ledger.reverse(userId, payment.journalEntryId(), payment.paymentDate());
        jdbc.sql("UPDATE payments SET reversed_at = now(), updated_at = now() WHERE id = ?").params(payment.id())
                .update();
    }

    /** Despesa debita a categoria e credita a conta; receita faz o contrário. */
    private UUID post(Target target, PaymentAccount account, UUID paymentId, BigDecimal value, LocalDate date) {
        // O saldo soma todos os lançamentos e já começa com o que veio antes da abertura.
        if (date.isAfter(LocalDate.now(ZONE)) || date.isBefore(account.openingDate())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "INVALID_PAYMENT_DATE",
                    "A data do pagamento deve estar entre a abertura da conta e hoje.");
        }
        Money amount = new Money(value, Money.BRL);
        UUID category = categoryAccount(target);
        return ledger.post(target.userId(), new JournalEntry(date, "PAYMENT", paymentId, null,
                target.type() == CategoryType.EXPENSE
                        ? List.of(Posting.debit(category, amount), Posting.credit(account.ledgerAccountId(), amount))
                        : List.of(Posting.debit(account.ledgerAccountId(), amount), Posting.credit(category, amount))));
    }

    /** Cada categoria tem a sua conta contábil, aberta no primeiro pagamento. */
    private UUID categoryAccount(Target target) {
        UUID category = target.categoryId();
        return ledger.openAccount(target.userId(),
                category == null ? "uncategorized:" + target.type() : "category:" + category,
                category == null ? "Sem categoria" : categories.nameOf(target.userId(), category),
                LedgerAccountType.valueOf(target.type().name()), Money.BRL);
    }

    /** O que define o lançamento de um pagamento, além da conta, do valor e da data. */
    record Target(UUID userId, UUID transactionId, CategoryType type, UUID categoryId) {
    }

    record Payment(UUID id, UUID accountId, UUID journalEntryId, BigDecimal amount, LocalDate paymentDate,
            boolean reversed) {

        Payment with(UUID accountId, BigDecimal amount, LocalDate paymentDate) {
            return new Payment(id, accountId, journalEntryId, amount, paymentDate, reversed);
        }

        boolean sameAs(Payment other) {
            return accountId.equals(other.accountId) && amount.compareTo(other.amount) == 0
                    && paymentDate.equals(other.paymentDate);
        }
    }
}
