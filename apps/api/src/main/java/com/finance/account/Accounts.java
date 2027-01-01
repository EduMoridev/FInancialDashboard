package com.finance.account;

import com.finance.account.AccountController.AccountResponse;
import com.finance.account.AccountController.AdjustBalanceRequest;
import com.finance.account.AccountController.CreateAccountRequest;
import com.finance.account.AccountController.UpdateAccountRequest;
import com.finance.ledger.JournalEntry;
import com.finance.ledger.Ledger;
import com.finance.ledger.LedgerAccountType;
import com.finance.ledger.Posting;
import com.finance.shared.ApiException;
import com.finance.shared.Idempotency;
import com.finance.shared.Money;
import com.finance.shared.MoneyResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.Currency;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Contas do proprietário. O saldo vem sempre do ledger. */
@Service
public class Accounts {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final LocalDate OLDEST_OPENING = LocalDate.of(1900, 1, 1);
    private static final BigDecimal LARGEST_AMOUNT = new BigDecimal("9999999999999999.99");

    private static final String SELECT = """
            SELECT id, ledger_account_id, name, type, currency_code, opening_balance, opening_date, version,
                   archived_at IS NOT NULL AS archived, last_adjustment_date
            FROM accounts
            """;

    private final JdbcClient jdbc;
    private final Ledger ledger;
    private final Idempotency idempotency;

    Accounts(JdbcClient jdbc, Ledger ledger, Idempotency idempotency) {
        this.jdbc = jdbc;
        this.ledger = ledger;
        this.idempotency = idempotency;
    }

    /** Diz se a conta existe, é deste dono e não está arquivada. */
    public boolean isActive(UUID userId, UUID id) {
        return jdbc.sql("SELECT EXISTS (SELECT FROM accounts WHERE user_id = ? AND id = ? AND archived_at IS NULL)")
                .params(userId, id).query(Boolean.class).single();
    }

    /** Impede o arquivo destas contas até o fim da transação. Recusa as que já estão arquivadas ou são de outro dono. */
    @Transactional(propagation = Propagation.MANDATORY)
    public Map<UUID, PaymentAccount> lockForPayment(UUID userId, Collection<UUID> ids) {
        List<Account> accounts = jdbc.sql(SELECT + "WHERE user_id = :userId AND id IN (:ids) ORDER BY id FOR SHARE")
                .param("userId", userId).param("ids", ids).query(Account.class).list();
        if (!accounts.stream().map(Account::id).toList().containsAll(ids)) {
            throw refused("INVALID_ACCOUNT", "Escolha uma conta ativa.");
        }
        if (accounts.stream().anyMatch(Account::archived)) {
            throw refused("ACCOUNT_ARCHIVED", "A conta deste pagamento está arquivada e não aceita lançamentos.");
        }
        return accounts.stream().collect(Collectors.toMap(Account::id,
                account -> new PaymentAccount(account.ledgerAccountId(), account.openingDate())));
    }

    @Transactional
    AccountResponse open(UUID userId, CreateAccountRequest request, String key) {
        if (!request.currency().equals(Money.BRL.getCurrencyCode())) {
            throw refused("CURRENCY_NOT_SUPPORTED", "Por enquanto, só é possível abrir contas em BRL.");
        }
        if (request.openingDate().isBefore(OLDEST_OPENING) || request.openingDate().isAfter(LocalDate.now(ZONE))) {
            throw refused("INVALID_OPENING_DATE", "A data de abertura deve estar entre 1900 e hoje.");
        }
        return find(userId, idempotency.once(userId, "accounts.open", key, request, () -> insert(userId, request)));
    }

    @Transactional(readOnly = true)
    List<AccountResponse> list(UUID userId) {
        return withBalances(userId, jdbc.sql(SELECT + "WHERE user_id = ? ORDER BY name, id").params(userId)
                .query(Account.class).list());
    }

    @Transactional(readOnly = true)
    AccountResponse find(UUID userId, UUID id) {
        return withBalances(userId, jdbc.sql(SELECT + "WHERE user_id = ? AND id = ?").params(userId, id)
                .query(Account.class).list()).stream().findFirst().orElseThrow(Accounts::notFound);
    }

    /** As recusas ficam dentro da operação: repetir um ajuste já feito devolve a conta, e não "saldo igual". */
    @Transactional
    AccountResponse adjust(UUID userId, UUID id, AdjustBalanceRequest request, String key) {
        idempotency.once(userId, "accounts.adjust", key, List.of(id, request), () -> {
            Account account = lock(userId, id);
            if (account.archived()) {
                throw archived();
            }
            BigDecimal difference = Money.brl(request.balance()).value()
                    .subtract(ledger.lock(userId, account.ledgerAccountId()).value());
            if (difference.signum() == 0) {
                throw refused("BALANCE_UNCHANGED", "O saldo informado é igual ao atual.");
            }
            if (difference.abs().compareTo(LARGEST_AMOUNT) > 0) {
                throw refused("ADJUSTMENT_TOO_LARGE", "A diferença passa do maior valor que um lançamento aceita.");
            }
            UUID equity = ledger.openAccount(userId, "balance-adjustments", "Ajustes de saldo",
                    LedgerAccountType.EQUITY, Money.BRL);
            LocalDate today = LocalDate.now(ZONE);
            jdbc.sql("UPDATE accounts SET last_adjustment_date = ? WHERE user_id = ? AND id = ?")
                    .params(today, userId, id).update();
            return post(userId, account.ledgerAccountId(), equity, difference, today, "ACCOUNT_ADJUSTMENT", id,
                    request.reason());
        });
        return find(userId, id);
    }

    @Transactional
    AccountResponse update(UUID userId, UUID id, UpdateAccountRequest request) {
        int updated = jdbc.sql("""
                UPDATE accounts SET name = ?, type = ?, version = version + 1, updated_at = now()
                WHERE user_id = ? AND id = ? AND version = ? AND archived_at IS NULL
                """).params(request.name(), request.type().name(), userId, id, request.version()).update();
        AccountResponse account = find(userId, id);
        if (updated == 0) {
            throw account.archived() ? archived() : new ApiException(HttpStatus.CONFLICT, "VERSION_CONFLICT",
                    "A conta mudou depois que esta página foi aberta. Recarregue antes de salvar.");
        }
        return account;
    }

    @Transactional
    AccountResponse archive(UUID userId, UUID id) {
        Account account = lock(userId, id);
        if (!account.archived()) {
            ledger.close(userId, account.ledgerAccountId());
            jdbc.sql("""
                    UPDATE accounts SET archived_at = now(), version = version + 1, updated_at = now()
                    WHERE user_id = ? AND id = ?
                    """).params(userId, id).update();
        }
        return find(userId, id);
    }

    /** Ajuste e arquivo travam primeiro a conta e depois a conta contábil, sempre nessa ordem. */
    private Account lock(UUID userId, UUID id) {
        return jdbc.sql(SELECT + "WHERE user_id = ? AND id = ? FOR UPDATE").params(userId, id)
                .query(Account.class).optional().orElseThrow(Accounts::notFound);
    }

    private UUID insert(UUID userId, CreateAccountRequest request) {
        UUID id = UUID.randomUUID();
        BigDecimal opening = Money.brl(request.openingBalance()).value();
        UUID ledgerAccount = ledger.openAccount(userId, "account:" + id, request.name(), LedgerAccountType.ASSET,
                Money.BRL);
        if (opening.signum() != 0) {
            UUID equity = ledger.openAccount(userId, "opening-balances", "Saldos de abertura",
                    LedgerAccountType.EQUITY, Money.BRL);
            post(userId, ledgerAccount, equity, opening, request.openingDate(), "ACCOUNT_OPENING", id, null);
        }
        jdbc.sql("""
                INSERT INTO accounts
                    (id, user_id, ledger_account_id, name, type, currency_code, opening_balance, opening_date)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """)
                .params(id, userId, ledgerAccount, request.name(), request.type().name(), request.currency(),
                        opening, request.openingDate())
                .update();
        return id;
    }

    /** Valor positivo debita a conta e credita o patrimônio; negativo inverte. */
    private UUID post(UUID userId, UUID ledgerAccount, UUID equity, BigDecimal value, LocalDate date,
            String sourceType, UUID accountId, String memo) {
        Money amount = new Money(value.abs(), Money.BRL);
        return ledger.post(userId, new JournalEntry(date, sourceType, accountId, memo, value.signum() > 0
                ? List.of(Posting.debit(ledgerAccount, amount), Posting.credit(equity, amount))
                : List.of(Posting.debit(equity, amount), Posting.credit(ledgerAccount, amount))));
    }

    private List<AccountResponse> withBalances(UUID userId, List<Account> accounts) {
        Map<UUID, Money> balances = ledger.balances(userId, accounts.stream().map(Account::ledgerAccountId).toList());
        return accounts.stream().map(account -> new AccountResponse(account.id(), account.name(), account.type(),
                MoneyResponse.of(balances.get(account.ledgerAccountId())),
                MoneyResponse.of(new Money(account.openingBalance(), Currency.getInstance(account.currencyCode()))),
                account.openingDate(), account.version(), account.archived(), account.lastAdjustmentDate())).toList();
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Conta não encontrada.");
    }

    private static ApiException archived() {
        return refused("ACCOUNT_ARCHIVED", "Esta conta está arquivada e não aceita mudanças.");
    }

    private static ApiException refused(String code, String detail) {
        return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, code, detail);
    }

    /** O que um pagamento precisa saber da conta. */
    public record PaymentAccount(UUID ledgerAccountId, LocalDate openingDate) {
    }

    private record Account(UUID id, UUID ledgerAccountId, String name, AccountType type, String currencyCode,
            BigDecimal openingBalance, LocalDate openingDate, long version, boolean archived,
            LocalDate lastAdjustmentDate) {
    }
}
