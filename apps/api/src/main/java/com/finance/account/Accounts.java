package com.finance.account;

import com.finance.account.AccountController.AccountResponse;
import com.finance.account.AccountController.CreateAccountRequest;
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
import java.util.Currency;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Contas do proprietário. O saldo vem sempre do ledger. */
@Service
class Accounts {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final LocalDate OLDEST_OPENING = LocalDate.of(1900, 1, 1);

    private static final String SELECT = """
            SELECT id, ledger_account_id, name, type, currency_code, opening_balance, opening_date FROM accounts
            """;

    private final JdbcClient jdbc;
    private final Ledger ledger;
    private final Idempotency idempotency;

    Accounts(JdbcClient jdbc, Ledger ledger, Idempotency idempotency) {
        this.jdbc = jdbc;
        this.ledger = ledger;
        this.idempotency = idempotency;
    }

    @Transactional
    AccountResponse open(UUID userId, CreateAccountRequest request, String key) {
        if (!request.currency().equals(Money.BRL.getCurrencyCode())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "CURRENCY_NOT_SUPPORTED",
                    "Por enquanto, só é possível abrir contas em BRL.");
        }
        if (request.openingDate().isBefore(OLDEST_OPENING) || request.openingDate().isAfter(LocalDate.now(ZONE))) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "INVALID_OPENING_DATE",
                    "A data de abertura deve estar entre 1900 e hoje.");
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
                .query(Account.class).list()).stream().findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Conta não encontrada."));
    }

    private UUID insert(UUID userId, CreateAccountRequest request) {
        UUID id = UUID.randomUUID();
        Money opening = Money.brl(request.openingBalance());
        UUID ledgerAccount = ledger.openAccount(userId, "account:" + id, request.name(), LedgerAccountType.ASSET,
                Money.BRL);
        if (opening.value().signum() != 0) {
            UUID equity = ledger.openAccount(userId, "opening-balances", "Saldos de abertura",
                    LedgerAccountType.EQUITY, Money.BRL);
            Money amount = new Money(opening.value().abs(), Money.BRL);
            ledger.post(userId, new JournalEntry(request.openingDate(), "ACCOUNT_OPENING", id, null,
                    opening.isPositive()
                            ? List.of(Posting.debit(ledgerAccount, amount), Posting.credit(equity, amount))
                            : List.of(Posting.debit(equity, amount), Posting.credit(ledgerAccount, amount))));
        }
        jdbc.sql("""
                INSERT INTO accounts
                    (id, user_id, ledger_account_id, name, type, currency_code, opening_balance, opening_date)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """)
                .params(id, userId, ledgerAccount, request.name(), request.type().name(), request.currency(),
                        opening.value(), request.openingDate())
                .update();
        return id;
    }

    private List<AccountResponse> withBalances(UUID userId, List<Account> accounts) {
        Map<UUID, Money> balances = ledger.balances(userId, accounts.stream().map(Account::ledgerAccountId).toList());
        return accounts.stream().map(account -> new AccountResponse(account.id(), account.name(), account.type(),
                MoneyResponse.of(balances.get(account.ledgerAccountId())),
                MoneyResponse.of(new Money(account.openingBalance(), Currency.getInstance(account.currencyCode()))),
                account.openingDate())).toList();
    }

    private record Account(UUID id, UUID ledgerAccountId, String name, AccountType type, String currencyCode,
            BigDecimal openingBalance, LocalDate openingDate) {
    }
}
