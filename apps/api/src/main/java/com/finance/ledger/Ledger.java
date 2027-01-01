package com.finance.ledger;

import java.util.Currency;
import java.util.UUID;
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

    public UUID openAccount(UUID userId, String code, String name, LedgerAccountType type, Currency currency) {
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO ledger_accounts (id, user_id, code, name, type, currency_code) VALUES (?, ?, ?, ?, ?, ?)")
                .params(id, userId, code, name, type.name(), currency.getCurrencyCode()).update();
        return id;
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
}
