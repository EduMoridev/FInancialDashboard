package com.finance.ledger;

import com.finance.shared.ApiException;
import com.finance.shared.Money;
import java.time.LocalDate;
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

/**
 * Livro de partidas dobradas, só de inclusão. Exige a transação de quem chama, para que o lançamento e o registro de
 * negócio sejam gravados juntos. O banco confere de novo equilíbrio, dono, moeda e imutabilidade (V005).
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class Ledger {

    private final JdbcClient jdbc;

    Ledger(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Devolve a conta que o proprietário já tem com este código ou abre uma. */
    public UUID openAccount(UUID userId, String code, String name, LedgerAccountType type, Currency currency) {
        // Com duas aberturas simultâneas, a segunda espera a primeira e então usa a mesma conta.
        jdbc.sql("""
                INSERT INTO ledger_accounts (id, user_id, code, name, type, currency_code) VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT (user_id, code) DO NOTHING
                """)
                .params(UUID.randomUUID(), userId, code, name, type.name(), currency.getCurrencyCode()).update();
        return jdbc.sql("SELECT id FROM ledger_accounts WHERE user_id = ? AND code = ?").params(userId, code)
                .query(UUID.class).single();
    }

    /** Débitos menos créditos de cada conta, na moeda dela. */
    public Map<UUID, Money> balances(UUID userId, Collection<UUID> accountIds) {
        if (accountIds.isEmpty()) {
            return Map.of();
        }
        return jdbc.sql("""
                SELECT a.id, a.currency_code,
                       coalesce(sum(CASE p.side WHEN 'DEBIT' THEN p.amount ELSE -p.amount END), 0) AS balance
                FROM ledger_accounts a LEFT JOIN ledger_postings p ON p.ledger_account_id = a.id
                WHERE a.user_id = :userId AND a.id IN (:accountIds)
                GROUP BY a.id
                """)
                .param("userId", userId).param("accountIds", accountIds)
                .query((row, index) -> Map.entry(row.getObject("id", UUID.class),
                        new Money(row.getBigDecimal("balance"), Currency.getInstance(row.getString("currency_code")))))
                .list().stream().collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    /** Impede lançamentos na conta até o fim da transação e devolve o saldo, que por isso não muda enquanto ela durar. */
    public Money lock(UUID userId, UUID accountId) {
        jdbc.sql("SELECT id FROM ledger_accounts WHERE user_id = ? AND id = ? FOR UPDATE").params(userId, accountId)
                .query(UUID.class).single();
        // Só depois da trava: uma consulta nova enxerga o que foi gravado durante a espera.
        return balances(userId, List.of(accountId)).get(accountId);
    }

    /** Encerra a conta, que precisa estar zerada (FIN-010). O banco recusa postings nela a partir daí (V009). */
    public void close(UUID userId, UUID accountId) {
        if (lock(userId, accountId).value().signum() != 0) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "ACCOUNT_HAS_BALANCE",
                    "Só é possível arquivar uma conta com saldo zero.");
        }
        jdbc.sql("UPDATE ledger_accounts SET active = false WHERE user_id = ? AND id = ?").params(userId, accountId)
                .update();
    }

    public UUID post(UUID userId, JournalEntry entry) {
        UUID id = UUID.randomUUID();
        jdbc.sql("""
                INSERT INTO journal_entries (id, user_id, business_date, source_type, source_id, memo)
                VALUES (:id, :userId, :date, :sourceType, :sourceId, :memo)
                """)
                .param("id", id).param("userId", userId).param("date", entry.date())
                .param("sourceType", entry.sourceType()).param("sourceId", entry.sourceId()).param("memo", entry.memo())
                .update();
        for (Posting posting : entry.postings()) {
            jdbc.sql("""
                    INSERT INTO ledger_postings
                        (user_id, journal_entry_id, ledger_account_id, side, amount, currency_code, amount_brl)
                    VALUES (:userId, :entryId, :accountId, :side, :amount, :currency, :amount)
                    """)
                    .param("userId", userId).param("entryId", id).param("accountId", posting.accountId())
                    .param("side", posting.side().name()).param("amount", posting.amount().value())
                    .param("currency", posting.amount().currency().getCurrencyCode())
                    .update();
        }
        return id;
    }

    /** @param date sem padrão de propósito: usar a data original ou a da correção é decisão de quem estorna (P-05) */
    public UUID reverse(UUID userId, UUID entryId, LocalDate date) {
        UUID id = UUID.randomUUID();
        // Com dois estornos simultâneos, o segundo espera o primeiro e então não grava nada.
        int inserted = jdbc.sql("""
                INSERT INTO journal_entries (id, user_id, business_date, source_type, source_id, reversal_of, memo)
                SELECT :id, user_id, :date, source_type, source_id, id, memo
                FROM journal_entries WHERE id = :entryId AND user_id = :userId
                ON CONFLICT (reversal_of) DO NOTHING
                """)
                .param("id", id).param("date", date).param("entryId", entryId).param("userId", userId)
                .update();
        if (inserted == 0) {
            throw exists(userId, entryId)
                    ? new ApiException(HttpStatus.CONFLICT, "ALREADY_REVERSED", "Este lançamento já foi estornado.")
                    : new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Lançamento não encontrado.");
        }
        jdbc.sql("""
                INSERT INTO ledger_postings
                    (user_id, journal_entry_id, ledger_account_id, side, amount, currency_code, amount_brl)
                SELECT user_id, :id, ledger_account_id, CASE side WHEN 'DEBIT' THEN 'CREDIT' ELSE 'DEBIT' END,
                       amount, currency_code, amount_brl
                FROM ledger_postings WHERE journal_entry_id = :entryId
                """)
                .param("id", id).param("entryId", entryId).update();
        return id;
    }

    private boolean exists(UUID userId, UUID entryId) {
        return jdbc.sql("SELECT EXISTS (SELECT FROM journal_entries WHERE id = ? AND user_id = ?)")
                .params(entryId, userId).query(Boolean.class).single();
    }
}
