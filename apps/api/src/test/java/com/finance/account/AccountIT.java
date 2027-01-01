package com.finance.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.finance.IntegrationTest;
import com.finance.account.AccountController.CreateAccountRequest;
import com.finance.ledger.JournalEntry;
import com.finance.ledger.Ledger;
import com.finance.ledger.LedgerAccountType;
import com.finance.ledger.Posting;
import com.finance.shared.Money;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

/** O ledger não pode ser limpo: cada teste usa um proprietário fictício novo. */
@IntegrationTest
class AccountIT {

    private static final String VALID = body("Conta de teste", "BRL", "5000.00", "2026-12-03");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private Accounts accounts;

    @Autowired
    private Ledger ledger;

    @Autowired
    private TransactionTemplate transaction;

    private UUID owner;

    @BeforeEach
    void startWithANewOwner() {
        owner = newOwner();
    }

    @Test
    void positiveOpeningDebitsTheAccount() throws Exception {
        String id = id(open("key", VALID).andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Conta de teste"))
                .andExpect(jsonPath("$.type").value("CHECKING"))
                .andExpect(jsonPath("$.balance.value").value("5000.00"))
                .andExpect(jsonPath("$.balance.currency").value("BRL"))
                .andExpect(jsonPath("$.openingBalance.value").value("5000.00"))
                .andExpect(jsonPath("$.openingDate").value("2026-12-03")));

        assertThat(postings()).containsExactlyInAnyOrder(
                "2026-12-03 DEBIT 5000.00 account:" + id, "2026-12-03 CREDIT 5000.00 opening-balances");
        mockMvc.perform(as(owner, get("/api/v1/accounts/" + id))).andExpect(status().isOk())
                .andExpect(jsonPath("$.balance.value").value("5000.00"));
    }

    @Test
    void negativeOpeningCreditsTheAccount() throws Exception {
        String id = id(open("key", body("Cheque especial", "BRL", "-150.00", "2026-12-03"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.balance.value").value("-150.00")));

        assertThat(postings()).containsExactlyInAnyOrder(
                "2026-12-03 CREDIT 150.00 account:" + id, "2026-12-03 DEBIT 150.00 opening-balances");
    }

    @Test
    void zeroOpeningPostsNothing() throws Exception {
        open("key", body("Conta nova", "BRL", "0", "2026-12-03")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.balance.value").value("0.00"));

        assertThat(postings()).isEmpty();
    }

    @Test
    void balanceFollowsTheLedger() throws Exception {
        String id = id(open("key", VALID));
        transaction.executeWithoutResult(status -> ledger.post(owner, new JournalEntry(LocalDate.of(2026, 12, 4),
                "TEST", UUID.randomUUID(), null, List.of(Posting.debit(ledgerAccount("opening-balances"), Money.brl("0.01")),
                        Posting.credit(ledgerAccount("account:" + id), Money.brl("0.01"))))));

        mockMvc.perform(as(owner, get("/api/v1/accounts"))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].balance.value").value("4999.99"))
                .andExpect(jsonPath("$[0].openingBalance.value").value("5000.00"));
    }

    @Test
    void repeatingTheRequestOpensOneAccount() throws Exception {
        String first = id(open("key", VALID));
        open("key", VALID).andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/accounts/" + first))
                .andExpect(jsonPath("$.id").value(first));
        open("key", body("Outra", "BRL", "5000.00", "2026-12-03")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));

        assertThat(count("accounts")).isEqualTo(1);
        assertThat(postings()).hasSize(2);
    }

    @Test
    void twoSimultaneousFirstAccountsShareTheOpeningAccount() throws Exception {
        CyclicBarrier start = new CyclicBarrier(2);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            List<Callable<Integer>> requests = List.of("first", "second").stream().<Callable<Integer>>map(key -> () -> {
                start.await();
                return open(key, VALID).andReturn().getResponse().getStatus();
            }).toList();
            for (Future<Integer> status : pool.invokeAll(requests)) {
                assertThat(status.get()).isEqualTo(201);
            }
        }

        assertThat(count("accounts")).isEqualTo(2);
        assertThat(count("ledger_accounts")).isEqualTo(3);
    }

    @Test
    void failureAfterPostingLeavesNothing() {
        // O nome cabe na conta contábil e não na conta, que é gravada por último.
        var request = new CreateAccountRequest("x".repeat(120), AccountType.CHECKING, "BRL", "10.00",
                LocalDate.of(2026, 12, 3));

        assertThatThrownBy(() -> accounts.open(owner, request, "key"))
                .isInstanceOf(DataIntegrityViolationException.class);

        for (String table : List.of("accounts", "ledger_accounts", "journal_entries", "ledger_postings",
                "idempotency_records")) {
            assertThat(count(table)).as(table).isZero();
        }
    }

    @Test
    void accountsOfAnotherOwnerDoNotExist() throws Exception {
        String id = id(open("key", VALID));
        UUID other = newOwner();

        mockMvc.perform(as(other, get("/api/v1/accounts/" + id))).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mockMvc.perform(as(other, get("/api/v1/accounts"))).andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @ParameterizedTest
    @CsvSource(textBlock = """
            130.50, DEBIT 30.50 account,  CREDIT 30.50 balance-adjustments
            80.00,  CREDIT 20.00 account, DEBIT 20.00 balance-adjustments
            -5,     CREDIT 105.00 account, DEBIT 105.00 balance-adjustments
            """)
    void adjustingPostsOnlyTheDifference(String balance, String account, String equity) throws Exception {
        String id = id(open("key", body("Conta", "BRL", "100.00", "2026-12-03"))
                .andExpect(jsonPath("$.lastAdjustmentDate").isEmpty()));
        String today = LocalDate.now(ZoneId.of("America/Sao_Paulo")).toString();

        adjust(id, "adjust", balance).andExpect(status().isOk())
                .andExpect(jsonPath("$.balance.value").value(Money.brl(balance).value().toPlainString()))
                .andExpect(jsonPath("$.openingBalance.value").value("100.00"))
                .andExpect(jsonPath("$.lastAdjustmentDate").value(today)).andExpect(jsonPath("$.version").value(0));

        assertThat(postings()).hasSize(4).contains(today + " " + account + ":" + id, today + " " + equity);
        assertThat(jdbc.sql("SELECT memo FROM journal_entries WHERE user_id = ? AND source_type = 'ACCOUNT_ADJUSTMENT'")
                .params(owner).query(String.class).single()).isEqualTo("Conferido com o extrato");
    }

    @Test
    void repeatingAnAdjustmentPostsOnceEvenAfterArchiving() throws Exception {
        String id = id(open("key", VALID));
        for (int attempt = 0; attempt < 2; attempt++) {
            adjust(id, "adjust", "0").andExpect(status().isOk()).andExpect(jsonPath("$.balance.value").value("0.00"));
        }
        archive(id).andExpect(status().isOk());
        adjust(id, "adjust", "0").andExpect(status().isOk()).andExpect(jsonPath("$.archived").value(true));
        assertThat(postings()).hasSize(4);

        String other = id(open("other", VALID));
        adjust(other, "adjust", "0").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
    }

    @Test
    void refusesAdjustmentsWithoutDifferenceOrTooLarge() throws Exception {
        String id = id(open("key", body("Conta", "BRL", "9999999999999999.99", "2026-12-03")));

        adjust(id, "adjust", "9999999999999999.99").andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("BALANCE_UNCHANGED"));
        adjust(id, "adjust", "-0.01").andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("ADJUSTMENT_TOO_LARGE"));
        // A recusa não gasta a chave.
        adjust(id, "adjust", "0").andExpect(status().isOk());
    }

    @Test
    void simultaneousAdjustmentsReachTheInformedBalanceOnce() throws Exception {
        String id = id(open("key", VALID));
        CyclicBarrier start = new CyclicBarrier(2);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            List<Callable<Integer>> requests = List.of("first", "second").stream().<Callable<Integer>>map(key -> () -> {
                start.await();
                return adjust(id, key, "70.00").andReturn().getResponse().getStatus();
            }).toList();
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> status : pool.invokeAll(requests)) {
                statuses.add(status.get());
            }
            assertThat(statuses).containsExactlyInAnyOrder(200, 422);
        }

        find(id).andExpect(jsonPath("$.balance.value").value("70.00"));
        assertThat(postings()).hasSize(4);
    }

    @Test
    void editingRequiresTheCurrentVersion() throws Exception {
        String id = id(open("key", VALID).andExpect(jsonPath("$.version").value(0)));

        edit(id, "Nome novo", 0).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Nome novo"))
                .andExpect(jsonPath("$.type").value("SAVINGS")).andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.balance.value").value("5000.00"));
        edit(id, "Nome atrasado", 0).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));

        find(id).andExpect(jsonPath("$.name").value("Nome novo"));
    }

    @Test
    void archivesOnlyWithoutBalanceAndThenRefusesChanges() throws Exception {
        String id = id(open("key", VALID));
        archive(id).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("ACCOUNT_HAS_BALANCE"));
        find(id).andExpect(jsonPath("$.archived").value(false));

        adjust(id, "zero", "0");
        for (int attempt = 0; attempt < 2; attempt++) {
            archive(id).andExpect(status().isOk()).andExpect(jsonPath("$.archived").value(true))
                    .andExpect(jsonPath("$.version").value(1));
        }

        adjust(id, "late", "10").andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("ACCOUNT_ARCHIVED"));
        edit(id, "Nome novo", 1).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("ACCOUNT_ARCHIVED"));
        assertThat(postings()).hasSize(4);
    }

    @Test
    void archivingWaitsForAPostingInProgress() throws Exception {
        String id = id(open("key", body("Conta", "BRL", "0", "2026-12-03")));
        try (ExecutorService pool = Executors.newSingleThreadExecutor()) {
            Future<String> archiving = transaction.execute(status -> {
                postTen(id);
                Future<String> request = pool.submit(() -> archive(id).andReturn().getResponse().getContentAsString());
                awaitBlockedRequest();
                return request;
            });
            assertThat(archiving.get()).contains("ACCOUNT_HAS_BALANCE");
        }
    }

    @Test
    void postingWaitsForAnArchivingInProgressAndIsRefused() throws Exception {
        String id = id(open("key", body("Conta", "BRL", "0", "2026-12-03")));
        try (ExecutorService pool = Executors.newSingleThreadExecutor()) {
            Future<?> posting = transaction.execute(status -> {
                accounts.archive(owner, UUID.fromString(id));
                Future<?> request = pool.submit(() -> transaction.executeWithoutResult(inner -> postTen(id)));
                awaitBlockedRequest();
                return request;
            });
            assertThatThrownBy(posting::get).hasMessageContaining("encerrada");
        }
        assertThat(postings()).isEmpty();
    }

    @Test
    void maintenanceOfAnotherOwnersAccountIsNotFound() throws Exception {
        String id = id(open("key", VALID));
        owner = newOwner();

        adjust(id, "adjust", "0").andExpect(status().isNotFound());
        edit(id, "Invasor", 0).andExpect(status().isNotFound());
        archive(id).andExpect(status().isNotFound());
    }

    @Test
    void refusesMalformedMaintenance() throws Exception {
        String id = id(open("key", VALID));

        adjust(id, "adjust", "10.001").andExpect(status().isBadRequest());
        send(post("/api/v1/accounts/" + id + "/adjustments").header("Idempotency-Key", "adjust"),
                "{\"balance\":\"10\",\"reason\":\" \"}").andExpect(status().isBadRequest());
        send(post("/api/v1/accounts/" + id + "/adjustments"), "{\"balance\":\"10\",\"reason\":\"Extrato\"}")
                .andExpect(status().isBadRequest());
        send(patch("/api/v1/accounts/" + id), "{\"name\":\"Sem versão\",\"type\":\"SAVINGS\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void requiresASession() throws Exception {
        mockMvc.perform(get("/api/v1/accounts")).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @CsvSource(textBlock = """
            '  ',   BRL, 10.00,               2026-12-03
            Conta,  brl, 10.00,               2026-12-03
            Conta,  BRL, 10.001,              2026-12-03
            Conta,  BRL, 1E999999999,         2026-12-03
            Conta,  BRL, 12345678901234567,   2026-12-03
            Conta,  BRL, '',                  2026-12-03
            Conta,  BRL, 10.00,               2026-02-30
            """)
    void refusesMalformedFields(String name, String currency, String balance, String date) throws Exception {
        open("key", body(name, currency, balance, date)).andExpect(status().isBadRequest());
        assertThat(count("accounts")).isZero();
    }

    @Test
    void refusesOtherCurrenciesEvenWithoutBalance() throws Exception {
        open("key", body("Conta", "USD", "0", "2026-12-03")).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("CURRENCY_NOT_SUPPORTED"));
    }

    @Test
    void refusesOpeningDatesOutOfRange() throws Exception {
        LocalDate today = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
        open("today", body("Conta", "BRL", "10.00", today.toString())).andExpect(status().isCreated());
        for (String date : List.of(today.plusDays(1).toString(), "1899-12-31")) {
            open(date, body("Conta", "BRL", "10.00", date)).andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.code").value("INVALID_OPENING_DATE"));
        }
    }

    @Test
    void requiresTheIdempotencyKey() throws Exception {
        mockMvc.perform(as(owner, post("/api/v1/accounts")).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 256})
    void refusesIdempotencyKeysOutOfSize(int size) throws Exception {
        open("k".repeat(size), VALID).andExpect(status().isBadRequest());
    }

    private ResultActions open(String key, String body) throws Exception {
        return send(post("/api/v1/accounts").header("Idempotency-Key", key), body);
    }

    private ResultActions adjust(String id, String key, String balance) throws Exception {
        return send(post("/api/v1/accounts/" + id + "/adjustments").header("Idempotency-Key", key), """
                {"balance":"%s","reason":"Conferido com o extrato"}
                """.formatted(balance));
    }

    private ResultActions edit(String id, String name, long version) throws Exception {
        return send(patch("/api/v1/accounts/" + id), """
                {"name":"%s","type":"SAVINGS","version":%d}
                """.formatted(name, version));
    }

    private ResultActions archive(String id) throws Exception {
        return send(post("/api/v1/accounts/" + id + "/archive"), "");
    }

    private ResultActions find(String id) throws Exception {
        return mockMvc.perform(as(owner, get("/api/v1/accounts/" + id)));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mockMvc.perform(as(owner, request).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private void postTen(String id) {
        UUID equity = ledger.openAccount(owner, "opening-balances", "Saldos de abertura", LedgerAccountType.EQUITY,
                Money.BRL);
        ledger.post(owner, new JournalEntry(LocalDate.of(2026, 12, 4), "TEST", UUID.randomUUID(), null,
                List.of(Posting.debit(ledgerAccount("account:" + id), Money.brl("10")),
                        Posting.credit(equity, Money.brl("10")))));
    }

    /** O Awaitility consulta em outra thread, fora da transação do teste. */
    private void awaitBlockedRequest() {
        await().until(() -> jdbc.sql("""
                SELECT count(*) FROM pg_stat_activity WHERE datname = current_database() AND wait_event_type = 'Lock'
                """).query(Integer.class).single() == 1);
    }

    private static MockHttpServletRequestBuilder as(UUID user, MockHttpServletRequestBuilder request) {
        // Sem csrf(): ele troca o repositório de tokens do contexto, que as outras classes também usam.
        return request.with(user(user.toString())).cookie(new Cookie("XSRF-TOKEN", "token-ficticio"))
                .header("X-XSRF-TOKEN", "token-ficticio");
    }

    private static String body(String name, String currency, String balance, String date) {
        return """
                {"name":"%s","type":"CHECKING","currency":"%s","openingBalance":"%s","openingDate":"%s"}
                """.formatted(name, currency, balance, date);
    }

    private static String id(ResultActions response) throws Exception {
        return JsonPath.read(response.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private UUID newOwner() {
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO users VALUES (?, ?, 'x', now(), now(), 0)").params(id, id + "@exemplo.test").update();
        return id;
    }

    private UUID ledgerAccount(String code) {
        return jdbc.sql("SELECT id FROM ledger_accounts WHERE user_id = ? AND code = ?").params(owner, code)
                .query(UUID.class).single();
    }

    private List<String> postings() {
        return jdbc.sql("""
                SELECT e.business_date || ' ' || p.side || ' ' || round(p.amount, 2) || ' ' || a.code
                FROM ledger_postings p
                JOIN journal_entries e ON e.id = p.journal_entry_id
                JOIN ledger_accounts a ON a.id = p.ledger_account_id
                WHERE p.user_id = ?
                """).params(owner).query(String.class).list();
    }

    private int count(String table) {
        return jdbc.sql("SELECT count(*) FROM " + table + " WHERE user_id = ?").params(owner)
                .query(Integer.class).single();
    }
}
