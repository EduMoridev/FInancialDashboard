package com.finance.transaction;

import com.finance.account.Accounts;
import com.finance.category.Categories;
import com.finance.category.CategoryType;
import com.finance.shared.ApiException;
import com.finance.shared.Idempotency;
import com.finance.shared.Money;
import com.finance.shared.MoneyResponse;
import com.finance.transaction.PaymentController.CorrectPaymentRequest;
import com.finance.transaction.Payments.Payment;
import com.finance.transaction.Payments.Target;
import com.finance.transaction.TransactionController.AmountRequest;
import com.finance.transaction.TransactionController.PaymentRequest;
import com.finance.transaction.TransactionController.PaymentResponse;
import com.finance.transaction.TransactionController.TransactionDetails;
import com.finance.transaction.TransactionController.TransactionPage;
import com.finance.transaction.TransactionController.TransactionRequest;
import com.finance.transaction.TransactionController.TransactionResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Receitas e despesas do proprietário. Sozinha, a transação não muda saldo: só o pagamento muda. */
@Service
class Transactions {

    private static final LocalDate OLDEST_DATE = LocalDate.of(1900, 1, 1);
    private static final LocalDate LATEST_DATE = LocalDate.of(2100, 12, 31);

    /** O estado é calculado na leitura, com a data de hoje em Brasília. */
    private static final String SELECT = """
            SELECT id, type, title, amount, paid, currency_code, transaction_date, due_date, category_id,
                   default_account_id, counterparty, payment_method, description, version,
                   CASE WHEN cancelled_at IS NOT NULL THEN 'CANCELLED'
                        WHEN paid = amount THEN 'SETTLED'
                        WHEN paid > 0 THEN 'PARTIALLY_PAID'
                        ELSE 'PENDING' END AS payment_status,
                   CASE WHEN cancelled_at IS NOT NULL OR paid = amount THEN 'CLOSED'
                        WHEN due_date < (now() AT TIME ZONE 'America/Sao_Paulo')::date THEN 'OVERDUE'
                        WHEN transaction_date > (now() AT TIME ZONE 'America/Sao_Paulo')::date THEN 'SCHEDULED'
                        ELSE 'OPEN' END AS schedule_status
            FROM transactions t CROSS JOIN LATERAL (
                SELECT coalesce(sum(p.amount), 0) AS paid FROM payments p
                WHERE p.transaction_id = t.id AND p.reversed_at IS NULL) totals
            """;

    private final JdbcClient jdbc;
    private final Idempotency idempotency;
    private final Categories categories;
    private final Accounts accounts;
    private final Payments payments;

    Transactions(JdbcClient jdbc, Idempotency idempotency, Categories categories, Accounts accounts,
            Payments payments) {
        this.jdbc = jdbc;
        this.idempotency = idempotency;
        this.categories = categories;
        this.accounts = accounts;
        this.payments = payments;
    }

    @Transactional
    TransactionResponse create(UUID userId, TransactionRequest request, String key) {
        return find(userId, idempotency.once(userId, "transactions.create", key, request, () -> {
            check(request);
            checkCategory(userId, request);
            checkAccount(userId, request);
            UUID id = UUID.randomUUID();
            save("""
                    INSERT INTO transactions (type, title, amount, currency_code, transaction_date, due_date, category_id,
                        default_account_id, counterparty, payment_method, description, user_id, id)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, userId, id, request);
            if (request.payment() != null) {
                payments.pay(new Target(userId, id, request.type(), request.categoryId()),
                        request.payment().accountId(), amount(request.amount()), request.payment().paymentDate());
            }
            return id;
        }));
    }

    @Transactional(readOnly = true)
    TransactionPage list(UUID userId, int page, int size) {
        long total = jdbc.sql("SELECT count(*) FROM transactions WHERE user_id = ?").params(userId)
                .query(Long.class).single();
        List<TransactionResponse> items = jdbc.sql(SELECT + """
                WHERE user_id = ? ORDER BY transaction_date DESC, created_at DESC, id LIMIT ? OFFSET ?
                """).params(userId, size, (long) page * size).query(Row.class).stream().map(Row::toResponse).toList();
        return new TransactionPage(items, page, size, total, Math.ceilDiv(total, size));
    }

    @Transactional(readOnly = true)
    TransactionResponse find(UUID userId, UUID id) {
        return read(userId, id).toResponse();
    }

    /** Uma só fotografia do banco: a versão devolvida é a dos pagamentos mostrados. */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    TransactionDetails details(UUID userId, UUID id) {
        return new TransactionDetails(find(userId, id), payments.list(id).stream()
                .map(payment -> new PaymentResponse(payment.id(), payment.accountId(),
                        MoneyResponse.of(new Money(payment.amount(), Money.BRL)), payment.paymentDate(),
                        payment.reversed()))
                .toList());
    }

    /** As recusas ficam dentro da operação: repetir um pagamento já feito devolve a transação, e não "valor maior". */
    @Transactional
    TransactionResponse pay(UUID userId, UUID id, PaymentRequest request, String key) {
        idempotency.once(userId, "transactions.pay", key, List.of(id, request), () -> {
            Row current = lock(userId, id);
            if (current.paymentStatus() == PaymentStatus.CANCELLED) {
                throw cancelled();
            }
            BigDecimal amount = amount(request.amount());
            if (amount.compareTo(current.amount().subtract(current.paid())) > 0) {
                throw exceedsRemaining();
            }
            touch(userId, id);
            return payments.pay(new Target(userId, id, current.type(), current.categoryId()), request.accountId(),
                    amount, request.paymentDate());
        });
        return find(userId, id);
    }

    @Transactional
    TransactionResponse update(UUID userId, UUID id, TransactionRequest request) {
        Row current = lock(userId, id);
        if (current.paymentStatus() == PaymentStatus.CANCELLED) {
            throw cancelled();
        }
        checkVersion(current, request.version());
        check(request);
        List<Payment> paid = payments.active(id);
        if (!paid.isEmpty() && current.type() != request.type()) {
            throw refused("TRANSACTION_HAS_PAYMENTS",
                    "Estorne os pagamentos antes de trocar entre receita e despesa.");
        }
        BigDecimal amount = amount(request.amount());
        // Paga de uma vez: o pagamento acompanha o novo valor.
        boolean paidAtOnce = paid.size() == 1 && current.paymentStatus() == PaymentStatus.SETTLED;
        if (!paidAtOnce && amount.compareTo(current.paid()) < 0) {
            throw refused("AMOUNT_BELOW_PAID", "O valor não pode ficar abaixo do que já foi pago.");
        }
        // Categoria ou conta arquivada depois do cadastro não impede corrigir o resto.
        if (current.type() != request.type() || !Objects.equals(current.categoryId(), request.categoryId())) {
            checkCategory(userId, request);
        }
        if (!Objects.equals(current.defaultAccountId(), request.defaultAccountId())) {
            checkAccount(userId, request);
        }
        save("""
                UPDATE transactions SET type = ?, title = ?, amount = ?, currency_code = ?, transaction_date = ?,
                    due_date = ?, category_id = ?, default_account_id = ?, counterparty = ?, payment_method = ?,
                    description = ?, version = version + 1, updated_at = now()
                WHERE user_id = ? AND id = ?
                """, userId, id, request);
        boolean moved = !Objects.equals(current.categoryId(), request.categoryId());
        if (!paid.isEmpty() && (moved || paidAtOnce && amount.compareTo(current.amount()) != 0)) {
            payments.replace(new Target(userId, id, request.type(), request.categoryId()), paid, payment ->
                    paidAtOnce ? payment.with(payment.accountId(), amount, payment.paymentDate()) : payment);
        }
        return find(userId, id);
    }

    @Transactional
    TransactionResponse correctPayment(UUID userId, UUID paymentId, CorrectPaymentRequest request) {
        UUID id = payments.transactionOf(userId, paymentId);
        Row current = lock(userId, id);
        checkVersion(current, request.version());
        Payment before = activePayment(id, paymentId).orElseThrow(
                () -> refused("PAYMENT_REVERSED", "Este pagamento foi estornado e não aceita mudanças."));
        Payment after = before.with(request.accountId(), amount(request.amount()), request.paymentDate());
        if (after.amount().subtract(before.amount()).compareTo(current.amount().subtract(current.paid())) > 0) {
            throw exceedsRemaining();
        }
        if (!after.sameAs(before)) {
            payments.replace(new Target(userId, id, current.type(), current.categoryId()), List.of(before),
                    payment -> after);
            touch(userId, id);
        }
        return find(userId, id);
    }

    @Transactional
    TransactionResponse reversePayment(UUID userId, UUID paymentId) {
        UUID id = payments.transactionOf(userId, paymentId);
        lock(userId, id);
        activePayment(id, paymentId).ifPresent(payment -> {
            payments.reverse(userId, payment);
            touch(userId, id);
        });
        return find(userId, id);
    }

    @Transactional
    TransactionResponse cancel(UUID userId, UUID id) {
        Row current = lock(userId, id);
        if (current.paymentStatus() != PaymentStatus.CANCELLED) {
            if (current.paid().signum() > 0) {
                throw refused("TRANSACTION_HAS_PAYMENTS", "Estorne os pagamentos antes de cancelar.");
            }
            jdbc.sql("UPDATE transactions SET cancelled_at = now() WHERE user_id = ? AND id = ?").params(userId, id)
                    .update();
            touch(userId, id);
        }
        return find(userId, id);
    }

    private Optional<Payment> activePayment(UUID id, UUID paymentId) {
        return payments.active(id).stream().filter(payment -> payment.id().equals(paymentId)).findFirst();
    }

    private static void checkVersion(Row current, long version) {
        if (current.version() != version) {
            throw new ApiException(HttpStatus.CONFLICT, "VERSION_CONFLICT",
                    "A transação mudou depois que esta página foi aberta. Recarregue antes de salvar.");
        }
    }

    private static void check(TransactionRequest request) {
        amount(request.amount());
        if (outOfRange(request.transactionDate()) || request.dueDate() != null && outOfRange(request.dueDate())) {
            throw refused("INVALID_DATE", "As datas devem estar entre 1900 e 2100.");
        }
    }

    private static BigDecimal amount(AmountRequest amount) {
        if (!amount.currency().equals(Money.BRL.getCurrencyCode())) {
            throw refused("CURRENCY_NOT_SUPPORTED", "Por enquanto, só é possível registrar valores em BRL.");
        }
        return Money.brl(amount.value()).value();
    }

    private static boolean outOfRange(LocalDate date) {
        return date.isBefore(OLDEST_DATE) || date.isAfter(LATEST_DATE);
    }

    private void checkCategory(UUID userId, TransactionRequest request) {
        if (request.categoryId() != null && !categories.isSelectable(userId, request.categoryId(), request.type())) {
            throw refused("INVALID_CATEGORY", "Escolha uma categoria ativa, do mesmo tipo da transação.");
        }
    }

    private void checkAccount(UUID userId, TransactionRequest request) {
        if (request.defaultAccountId() != null && !accounts.isActive(userId, request.defaultAccountId())) {
            throw refused("INVALID_ACCOUNT", "Escolha uma conta ativa.");
        }
    }

    private void save(String sql, UUID userId, UUID id, TransactionRequest request) {
        jdbc.sql(sql).params(request.type().name(), request.title().strip(), amount(request.amount()),
                request.amount().currency(), request.transactionDate(), request.dueDate(), request.categoryId(),
                request.defaultAccountId(), blankToNull(request.counterparty()),
                request.paymentMethod() == null ? null : request.paymentMethod().name(),
                blankToNull(request.description()), userId, id).update();
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }

    /** Pagar, corrigir, estornar e cancelar mudam a versão, para uma aba antiga não editar sem ver a mudança. */
    private void touch(UUID userId, UUID id) {
        jdbc.sql("UPDATE transactions SET version = version + 1, updated_at = now() WHERE user_id = ? AND id = ?")
                .params(userId, id).update();
    }

    private Row lock(UUID userId, UUID id) {
        jdbc.sql("SELECT id FROM transactions WHERE user_id = ? AND id = ? FOR UPDATE").params(userId, id)
                .query(UUID.class).optional();
        // Só depois da trava: uma consulta nova enxerga os pagamentos gravados durante a espera.
        return read(userId, id);
    }

    private Row read(UUID userId, UUID id) {
        return jdbc.sql(SELECT + "WHERE user_id = ? AND id = ?").params(userId, id).query(Row.class).optional()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Transação não encontrada."));
    }

    private static ApiException exceedsRemaining() {
        return refused("PAYMENT_EXCEEDS_REMAINING_AMOUNT", "O pagamento é maior que o valor que falta.");
    }

    private static ApiException cancelled() {
        return refused("TRANSACTION_CANCELLED", "Esta transação foi cancelada e não aceita mudanças.");
    }

    private static ApiException refused(String code, String detail) {
        return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, code, detail);
    }

    private record Row(UUID id, CategoryType type, String title, BigDecimal amount, BigDecimal paid,
            String currencyCode, LocalDate transactionDate, LocalDate dueDate, UUID categoryId, UUID defaultAccountId, String counterparty,
            PaymentMethod paymentMethod, String description, long version, PaymentStatus paymentStatus,
            ScheduleStatus scheduleStatus) {

        TransactionResponse toResponse() {
            return new TransactionResponse(id, type, title, money(amount), money(paid), money(amount.subtract(paid)),
                    transactionDate, dueDate, categoryId, defaultAccountId, counterparty, paymentMethod, description, paymentStatus,
                    scheduleStatus, version);
        }

        private MoneyResponse money(BigDecimal value) {
            return MoneyResponse.of(new Money(value, Currency.getInstance(currencyCode)));
        }
    }
}
