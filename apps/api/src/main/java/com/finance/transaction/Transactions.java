package com.finance.transaction;

import com.finance.account.Accounts;
import com.finance.category.Categories;
import com.finance.category.CategoryType;
import com.finance.shared.ApiException;
import com.finance.shared.Idempotency;
import com.finance.shared.Money;
import com.finance.shared.MoneyResponse;
import com.finance.transaction.TransactionController.TransactionPage;
import com.finance.transaction.TransactionController.TransactionRequest;
import com.finance.transaction.TransactionController.TransactionResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Receitas e despesas do proprietário. Sozinha, a transação não muda saldo: só o pagamento muda. */
@Service
class Transactions {

    private static final LocalDate OLDEST_DATE = LocalDate.of(1900, 1, 1);
    private static final LocalDate LATEST_DATE = LocalDate.of(2100, 12, 31);

    /** O estado é calculado na leitura, com a data de hoje em Brasília. */
    private static final String SELECT = """
            SELECT id, type, title, amount, currency_code, transaction_date, due_date, category_id, default_account_id,
                   counterparty, payment_method, description, version,
                   CASE WHEN cancelled_at IS NULL THEN 'PENDING' ELSE 'CANCELLED' END AS payment_status,
                   CASE WHEN cancelled_at IS NOT NULL THEN 'CLOSED'
                        WHEN due_date < (now() AT TIME ZONE 'America/Sao_Paulo')::date THEN 'OVERDUE'
                        WHEN transaction_date > (now() AT TIME ZONE 'America/Sao_Paulo')::date THEN 'SCHEDULED'
                        ELSE 'OPEN' END AS schedule_status
            FROM transactions
            """;

    private final JdbcClient jdbc;
    private final Idempotency idempotency;
    private final Categories categories;
    private final Accounts accounts;

    Transactions(JdbcClient jdbc, Idempotency idempotency, Categories categories, Accounts accounts) {
        this.jdbc = jdbc;
        this.idempotency = idempotency;
        this.categories = categories;
        this.accounts = accounts;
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
        return read(userId, id, "").toResponse();
    }

    @Transactional
    TransactionResponse update(UUID userId, UUID id, TransactionRequest request) {
        Row current = read(userId, id, " FOR UPDATE");
        if (current.paymentStatus() == PaymentStatus.CANCELLED) {
            throw refused("TRANSACTION_CANCELLED", "Esta transação foi cancelada e não aceita mudanças.");
        }
        if (current.version() != request.version()) {
            throw new ApiException(HttpStatus.CONFLICT, "VERSION_CONFLICT",
                    "A transação mudou depois que esta página foi aberta. Recarregue antes de salvar.");
        }
        check(request);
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
        return find(userId, id);
    }

    @Transactional
    TransactionResponse cancel(UUID userId, UUID id) {
        jdbc.sql("""
                UPDATE transactions SET cancelled_at = now(), version = version + 1, updated_at = now()
                WHERE user_id = ? AND id = ? AND cancelled_at IS NULL
                """).params(userId, id).update();
        return find(userId, id);
    }

    private static void check(TransactionRequest request) {
        if (!request.amount().currency().equals(Money.BRL.getCurrencyCode())) {
            throw refused("CURRENCY_NOT_SUPPORTED", "Por enquanto, só é possível registrar transações em BRL.");
        }
        if (outOfRange(request.transactionDate()) || request.dueDate() != null && outOfRange(request.dueDate())) {
            throw refused("INVALID_DATE", "As datas devem estar entre 1900 e 2100.");
        }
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
        jdbc.sql(sql).params(request.type().name(), request.title().strip(), Money.brl(request.amount().value()).value(),
                request.amount().currency(), request.transactionDate(), request.dueDate(), request.categoryId(),
                request.defaultAccountId(), blankToNull(request.counterparty()),
                request.paymentMethod() == null ? null : request.paymentMethod().name(),
                blankToNull(request.description()), userId, id).update();
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }

    private Row read(UUID userId, UUID id, String lock) {
        return jdbc.sql(SELECT + "WHERE user_id = ? AND id = ?" + lock).params(userId, id).query(Row.class).optional()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Transação não encontrada."));
    }

    private static ApiException refused(String code, String detail) {
        return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, code, detail);
    }

    private record Row(UUID id, CategoryType type, String title, BigDecimal amount, String currencyCode,
            LocalDate transactionDate, LocalDate dueDate, UUID categoryId, UUID defaultAccountId, String counterparty,
            PaymentMethod paymentMethod, String description, long version, PaymentStatus paymentStatus,
            ScheduleStatus scheduleStatus) {

        TransactionResponse toResponse() {
            return new TransactionResponse(id, type, title,
                    MoneyResponse.of(new Money(amount, Currency.getInstance(currencyCode))), transactionDate, dueDate,
                    categoryId, defaultAccountId, counterparty, paymentMethod, description, paymentStatus,
                    scheduleStatus, version);
        }
    }
}
