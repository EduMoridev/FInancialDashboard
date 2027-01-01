package com.finance.transaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.finance.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
class PaymentIT {

    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
    private static final String DECEMBER = "2026-12-10";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private JsonMapper json;

    @Autowired
    private TransactionTemplate transaction;

    private UUID owner;
    private String account;

    @BeforeEach
    void startWithANewOwnerAndAccount() throws Exception {
        owner = newOwner();
        account = account("1000.00");
    }

    @Test
    void paysInPartsFromDifferentAccounts() throws Exception {
        String other = account("5000.00");
        String category = category("EXPENSE");
        String id = transaction("1000.00", "categoryId", category, "dueDate", TODAY.plusDays(5).toString());

        pay(id, "a", account, "400.00", DECEMBER).andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").value("PARTIALLY_PAID"))
                .andExpect(jsonPath("$.scheduleStatus").value("OPEN"))
                .andExpect(jsonPath("$.paidAmount.value").value("400.00"))
                .andExpect(jsonPath("$.remainingAmount.value").value("600.00"))
                .andExpect(jsonPath("$.version").value(1));
        pay(id, "b", other, "600.00", "2026-12-11").andExpect(jsonPath("$.paymentStatus").value("SETTLED"))
                .andExpect(jsonPath("$.scheduleStatus").value("CLOSED"))
                .andExpect(jsonPath("$.remainingAmount.value").value("0.00"));

        assertThat(balance(account)).isEqualTo("600.00");
        assertThat(balance(other)).isEqualTo("4400.00");
        assertThat(postings()).containsExactlyInAnyOrder(
                "2026-12-10 DEBIT category:" + category + " 400.00", "2026-12-10 CREDIT account:" + account + " 400.00",
                "2026-12-11 DEBIT category:" + category + " 600.00", "2026-12-11 CREDIT account:" + other + " 600.00");
        find(id).andExpect(jsonPath("$.transaction.paymentStatus").value("SETTLED"))
                .andExpect(jsonPath("$.payments.length()").value(2))
                .andExpect(jsonPath("$.payments[0].accountId").value(account))
                .andExpect(jsonPath("$.payments[0].amount.value").value("400.00"))
                .andExpect(jsonPath("$.payments[0].paymentDate").value(DECEMBER))
                .andExpect(jsonPath("$.payments[0].reversed").value(false));
        list().andExpect(jsonPath("$.items[0].paidAmount.value").value("1000.00"));
    }

    @Test
    void recordsWhatWasAlreadyPaidInOneStep() throws Exception {
        Map<String, Object> paid = fields("150.00", "payment", Map.of("accountId", account, "paymentDate", DECEMBER));
        for (int attempt = 0; attempt < 2; attempt++) {
            create("mesma", paid).andExpect(status().isCreated())
                    .andExpect(jsonPath("$.paymentStatus").value("SETTLED"));
        }
        assertThat(balance(account)).isEqualTo("850.00");

        // Se o pagamento é recusado, a transação também não fica.
        refused(create("outra", fields("150.00", "payment", Map.of("accountId", account, "paymentDate", "2025-12-31"))),
                "INVALID_PAYMENT_DATE");
        list().andExpect(jsonPath("$.totalElements").value(1));
        create("sem conta", fields("150.00", "payment", Map.of("paymentDate", DECEMBER)))
                .andExpect(status().isBadRequest());
        paid.put("version", 0);
        update(transaction("1.00"), paid).andExpect(status().isBadRequest());
    }

    @Test
    void incomeIncreasesTheBalance() throws Exception {
        String id = transaction("250.50", "type", "INCOME");

        pay(id, "a", account, "250.50", DECEMBER).andExpect(jsonPath("$.paymentStatus").value("SETTLED"));

        assertThat(balance(account)).isEqualTo("1250.50");
        assertThat(postings()).containsExactlyInAnyOrder("2026-12-10 DEBIT account:" + account + " 250.50",
                "2026-12-10 CREDIT uncategorized:INCOME 250.50");
    }

    @Test
    void refusesMoreThanWhatRemains() throws Exception {
        String id = transaction("1000.00", "dueDate", TODAY.minusDays(1).toString());
        pay(id, "a", account, "400.00", DECEMBER).andExpect(jsonPath("$.paymentStatus").value("PARTIALLY_PAID"))
                .andExpect(jsonPath("$.scheduleStatus").value("OVERDUE"));

        refused(pay(id, "b", account, "600.01", DECEMBER), "PAYMENT_EXCEEDS_REMAINING_AMOUNT");

        assertThat(balance(account)).isEqualTo("600.00");
        assertThat(postings()).hasSize(2);
        // A recusa não gasta a chave.
        pay(id, "b", account, "600.00", DECEMBER).andExpect(jsonPath("$.paymentStatus").value("SETTLED"));
    }

    @Test
    void repeatingTheKeyPaysOnlyOnce() throws Exception {
        String id = transaction("100.00");
        for (int attempt = 0; attempt < 2; attempt++) {
            pay(id, "mesma", account, "100.00", DECEMBER).andExpect(status().isOk())
                    .andExpect(jsonPath("$.paymentStatus").value("SETTLED")).andExpect(jsonPath("$.version").value(1));
        }
        pay(id, "mesma", account, "99.00", DECEMBER).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
        assertThat(balance(account)).isEqualTo("900.00");
    }

    @Test
    void simultaneousPaymentsNeverExceedTheAmount() throws Exception {
        String id = transaction("100.00");

        String second = whileChanging(() -> pay(id, "a", account, "60.00", DECEMBER),
                () -> pay(id, "b", account, "60.00", DECEMBER));

        assertThat(second).contains("PAYMENT_EXCEEDS_REMAINING_AMOUNT");
        assertThat(balance(account)).isEqualTo("940.00");
    }

    @Test
    void payingAndCancellingWaitForEachOther() throws Exception {
        String paid = transaction("100.00");
        assertThat(whileChanging(() -> pay(paid, "a", account, "60.00", DECEMBER), () -> cancel(paid)))
                .contains("TRANSACTION_HAS_PAYMENTS");

        String cancelled = transaction("100.00");
        assertThat(whileChanging(() -> cancel(cancelled), () -> pay(cancelled, "b", account, "60.00", DECEMBER)))
                .contains("TRANSACTION_CANCELLED");
        assertThat(balance(account)).isEqualTo("940.00");
    }

    @Test
    void payingAndArchivingWaitForEachOther() throws Exception {
        String id = transaction("100.00");
        String empty = account("0");
        assertThat(whileChanging(() -> pay(id, "a", empty, "60.00", DECEMBER), () -> archive(empty)))
                .contains("ACCOUNT_HAS_BALANCE");

        String archived = account("0");
        assertThat(whileChanging(() -> archive(archived), () -> pay(id, "b", archived, "40.00", DECEMBER)))
                .contains("ACCOUNT_ARCHIVED");
        find(id).andExpect(jsonPath("$.transaction.remainingAmount.value").value("40.00"));
    }

    @Test
    void aCorrectionStaysOnTheOriginalDate() throws Exception {
        String id = transaction("100.00");
        pay(id, "a", account, "100.00", DECEMBER);

        correct(id, account, "80.00", DECEMBER, 1).andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").value("PARTIALLY_PAID"))
                .andExpect(jsonPath("$.remainingAmount.value").value("20.00"))
                .andExpect(jsonPath("$.version").value(2));

        assertThat(balance(account)).isEqualTo("920.00");
        assertThat(postings()).containsExactlyInAnyOrder(
                "2026-12-10 DEBIT uncategorized:EXPENSE 100.00", "2026-12-10 CREDIT account:" + account + " 100.00",
                "2026-12-10 CREDIT uncategorized:EXPENSE 100.00", "2026-12-10 DEBIT account:" + account + " 100.00",
                "2026-12-10 DEBIT uncategorized:EXPENSE 80.00", "2026-12-10 CREDIT account:" + account + " 80.00");
        assertThat(jdbc.sql("""
                SELECT DISTINCT (posted_at AT TIME ZONE 'America/Sao_Paulo')::date FROM journal_entries
                WHERE user_id = ? AND source_type = 'PAYMENT'
                """).params(owner).query(LocalDate.class).list()).containsExactly(TODAY);
    }

    @Test
    void aCorrectionMayChangeTheAccountAndTheDate() throws Exception {
        String other = account("500.00");
        String id = transaction("100.00", "type", "INCOME");
        pay(id, "a", account, "100.00", DECEMBER);

        correct(id, other, "100.00", "2026-12-12", 1).andExpect(jsonPath("$.paymentStatus").value("SETTLED"));

        assertThat(balance(account)).isEqualTo("1000.00");
        assertThat(balance(other)).isEqualTo("600.00");
        assertThat(postings()).contains("2026-12-10 CREDIT account:" + account + " 100.00",
                "2026-12-12 DEBIT account:" + other + " 100.00").hasSize(6);
        find(id).andExpect(jsonPath("$.payments.length()").value(1))
                .andExpect(jsonPath("$.payments[0].accountId").value(other))
                .andExpect(jsonPath("$.payments[0].paymentDate").value("2026-12-12"));
    }

    @Test
    void refusesInvalidCorrectionsAndKeepsThePayment() throws Exception {
        String id = transaction("100.00");
        pay(id, "a", account, "30.00", DECEMBER);
        pay(id, "b", account, "50.00", DECEMBER);

        refused(correct(id, account, "50.01", DECEMBER, 2), "PAYMENT_EXCEEDS_REMAINING_AMOUNT");
        refused(correct(id, account, "30.00", TODAY.plusDays(1).toString(), 2), "INVALID_PAYMENT_DATE");
        refused(correct(id, UUID.randomUUID().toString(), "30.00", DECEMBER, 2), "INVALID_ACCOUNT");
        correct(id, account, "40.00", DECEMBER, 1).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));
        // Salvar igual não gera lançamento nem muda a versão.
        correct(id, account, "30", DECEMBER, 2).andExpect(status().isOk()).andExpect(jsonPath("$.version").value(2));

        assertThat(postings()).hasSize(4);
        correct(id, account, "50.00", DECEMBER, 2).andExpect(jsonPath("$.paymentStatus").value("SETTLED"));
    }

    @Test
    void aFailureInTheMiddleKeepsTheOldPayment() throws Exception {
        String broken = account("500.00");
        String id = transaction("100.00");
        pay(id, "a", account, "100.00", DECEMBER);
        // O estorno é gravado antes, e só então o banco recusa o novo lançamento.
        jdbc.sql("UPDATE ledger_accounts SET active = false WHERE code = ?").params("account:" + broken).update();

        correct(id, broken, "100.00", DECEMBER, 1).andExpect(status().isInternalServerError());

        assertThat(postings()).hasSize(2);
        assertThat(balance(account)).isEqualTo("900.00");
        find(id).andExpect(jsonPath("$.payments[0].accountId").value(account))
                .andExpect(jsonPath("$.transaction.version").value(1));
    }

    @Test
    void reversingReopensTheTransaction() throws Exception {
        String id = transaction("100.00");
        pay(id, "a", account, "100.00", DECEMBER);
        String payment = payments(id).getFirst();

        for (int attempt = 0; attempt < 2; attempt++) {
            reverse(payment).andExpect(status().isOk()).andExpect(jsonPath("$.paymentStatus").value("PENDING"))
                    .andExpect(jsonPath("$.version").value(2));
        }

        assertThat(balance(account)).isEqualTo("1000.00");
        assertThat(postings()).hasSize(4).contains("2026-12-10 DEBIT account:" + account + " 100.00");
        find(id).andExpect(jsonPath("$.payments[0].reversed").value(true));
        refused(send(patch("/api/v1/payments/" + payment), correction(account, "10.00", DECEMBER, 2)),
                "PAYMENT_REVERSED");
        pay(id, "b", account, "100.00", DECEMBER).andExpect(jsonPath("$.paymentStatus").value("SETTLED"));
    }

    @Test
    void editingWhatWasPaidAtOnceCorrectsThePaymentToo() throws Exception {
        String category = category("EXPENSE");
        String id = transaction("100.00");
        pay(id, "a", account, "100.00", DECEMBER);

        // Valor e categoria juntos: um só estorno e um só lançamento novo.
        update(id, fields("80.00", "categoryId", category, "version", 1)).andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").value("SETTLED"))
                .andExpect(jsonPath("$.paidAmount.value").value("80.00")).andExpect(jsonPath("$.version").value(2));

        assertThat(balance(account)).isEqualTo("920.00");
        assertThat(postings()).hasSize(6).contains("2026-12-10 DEBIT category:" + category + " 80.00");
        update(id, fields("80.00", "title", "Só o título", "categoryId", category, "version", 2))
                .andExpect(status().isOk());
        assertThat(postings()).hasSize(6);
    }

    @Test
    void editingWhatWasPaidInPartsNeverGoesBelowThePaidAmount() throws Exception {
        String id = transaction("100.00");
        pay(id, "a", account, "40.00", DECEMBER);
        refused(update(id, fields("39.99", "version", 1)), "AMOUNT_BELOW_PAID");
        pay(id, "b", account, "60.00", DECEMBER);
        refused(update(id, fields("99.99", "version", 2)), "AMOUNT_BELOW_PAID");

        update(id, fields("120.00", "version", 2)).andExpect(jsonPath("$.remainingAmount.value").value("20.00"));
        update(id, fields("100.00", "version", 3)).andExpect(jsonPath("$.paymentStatus").value("SETTLED"));
        assertThat(postings()).hasSize(4);

        update(id, fields("100.00", "categoryId", category("EXPENSE"), "version", 4)).andExpect(status().isOk());
        assertThat(postings()).hasSize(12);
        assertThat(balance(account)).isEqualTo("900.00");
    }

    @Test
    void theTypeChangesAndTheTransactionIsCancelledOnlyWithoutPayments() throws Exception {
        String id = transaction("100.00");
        pay(id, "a", account, "100.00", DECEMBER);
        refused(update(id, fields("100.00", "type", "INCOME", "version", 1)), "TRANSACTION_HAS_PAYMENTS");
        refused(cancel(id), "TRANSACTION_HAS_PAYMENTS");

        reverse(payments(id).getFirst());
        update(id, fields("100.00", "type", "INCOME", "version", 2)).andExpect(jsonPath("$.type").value("INCOME"));
        cancel(id).andExpect(jsonPath("$.paymentStatus").value("CANCELLED"));
    }

    @Test
    void anOldTabDoesNotEditAPaymentItHasNotSeen() throws Exception {
        String id = transaction("100.00");
        pay(id, "a", account, "100.00", DECEMBER);

        update(id, fields("80.00", "version", 0)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));
        assertThat(balance(account)).isEqualTo("900.00");
    }

    @Test
    void paymentsOfAnArchivedAccountStayAsTheyAre() throws Exception {
        String id = transaction("1000.00");
        pay(id, "a", account, "1000.00", DECEMBER);
        archive(account).andExpect(status().isOk());

        refused(correct(id, account("0"), "1000.00", DECEMBER, 1), "ACCOUNT_ARCHIVED");
        refused(reverse(payments(id).getFirst()), "ACCOUNT_ARCHIVED");
        refused(update(id, fields("900.00", "version", 1)), "ACCOUNT_ARCHIVED");
        refused(update(id, fields("1000.00", "categoryId", category("EXPENSE"), "version", 1)), "ACCOUNT_ARCHIVED");
        update(id, fields("1000.00", "title", "Só o título", "version", 1)).andExpect(status().isOk());
        assertThat(postings()).hasSize(2);
    }

    @Test
    void aPaymentDuringACorrectionSeesTheCorrectedAmount() throws Exception {
        String id = transaction("100.00");
        pay(id, "a", account, "40.00", DECEMBER);

        assertThat(whileChanging(() -> correct(id, account, "90.00", DECEMBER, 1),
                () -> pay(id, "b", account, "60.00", DECEMBER))).contains("PAYMENT_EXCEEDS_REMAINING_AMOUNT");
        assertThat(balance(account)).isEqualTo("910.00");
    }

    @Test
    void crossedAccountChangesDoNotBlockEachOther() throws Exception {
        String other = account("1000.00");
        String first = transaction("100.00");
        String second = transaction("100.00");
        pay(first, "a", account, "100.00", DECEMBER);
        pay(second, "b", other, "100.00", DECEMBER);

        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            for (int round = 0; round < 10; round++) {
                int version = round + 1;
                String from = round % 2 == 0 ? account : other;
                String to = round % 2 == 0 ? other : account;
                Future<Integer> one = pool.submit(() -> statusOf(correct(first, to, "100.00", DECEMBER, version)));
                Future<Integer> two = pool.submit(() -> statusOf(correct(second, from, "100.00", DECEMBER, version)));
                assertThat(List.of(one.get(), two.get())).containsOnly(200);
            }
        }
        assertThat(List.of(balance(account), balance(other))).containsOnly("900.00");
    }

    @Test
    void theDateGoesFromTheOpeningOfTheAccountToToday() throws Exception {
        String id = transaction("100.00", "transactionDate", TODAY.plusDays(30).toString());
        for (String wrong : new String[] {TODAY.plusDays(1).toString(), "2025-12-31"}) {
            refused(pay(id, "a", account, "10.00", wrong), "INVALID_PAYMENT_DATE");
        }
        pay(id, "a", account, "10.00", "2026-01-01").andExpect(status().isOk());
        pay(id, "b", account, "10.00", TODAY.toString()).andExpect(status().isOk());
        assertThat(balance(account)).isEqualTo("980.00");
    }

    @Test
    void anotherOwnersTransactionsAndAccountsAreInvisible() throws Exception {
        String id = transaction("100.00");
        pay(id, "a", account, "50.00", DECEMBER);
        String payment = payments(id).getFirst();
        String foreign = account;
        owner = newOwner();

        pay(id, "a", foreign, "10.00", DECEMBER).andExpect(status().isNotFound());
        reverse(payment).andExpect(status().isNotFound());
        send(patch("/api/v1/payments/" + payment), correction(foreign, "10.00", DECEMBER, 1))
                .andExpect(status().isNotFound());
        String mine = transaction("100.00");
        refused(pay(mine, "b", foreign, "10.00", DECEMBER), "INVALID_ACCOUNT");
        assertThat(postings()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1.00", "1.001", "1e3", "1234567890123"})
    void refusesMalformedAmounts(String value) throws Exception {
        pay(transaction("100.00"), "a", account, value, DECEMBER).andExpect(status().isBadRequest());
    }

    @Test
    void refusesMissingFieldsAndOtherCurrencies() throws Exception {
        String path = "/api/v1/transactions/" + transaction("100.00") + "/payments";
        Map<String, Object> complete = payment(account, "10.00", DECEMBER);
        send(post(path), complete).andExpect(status().isBadRequest());
        for (String field : complete.keySet()) {
            Map<String, Object> missing = new TreeMap<>(complete);
            missing.remove(field);
            send(post(path).header("Idempotency-Key", "a"), missing).andExpect(status().isBadRequest());
        }
        Map<String, Object> dollars = new TreeMap<>(complete);
        dollars.put("amount", Map.of("value", "10.00", "currency", "USD"));
        refused(send(post(path).header("Idempotency-Key", "a"), dollars), "CURRENCY_NOT_SUPPORTED");
    }

    /** Envia o pedido com a mudança ainda sem commit, espera ele parar na trava e devolve a resposta. */
    private String whileChanging(Callable<ResultActions> change, Callable<ResultActions> request) throws Exception {
        try (ExecutorService pool = Executors.newSingleThreadExecutor()) {
            Future<String> response = transaction.execute(status -> {
                try {
                    // O MockMvc atende nesta mesma thread, então a mudança entra nesta transação.
                    change.call().andExpect(status().isOk());
                } catch (Exception failure) {
                    throw new IllegalStateException(failure);
                }
                Future<String> sent = pool.submit(
                        () -> request.call().andReturn().getResponse().getContentAsString());
                // O Awaitility consulta em outra thread, fora desta transação.
                await().until(() -> jdbc.sql("""
                        SELECT count(*) FROM pg_stat_activity
                        WHERE datname = current_database() AND wait_event_type = 'Lock'
                        """).query(Integer.class).single() == 1);
                return sent;
            });
            return response.get();
        }
    }

    private static void refused(ResultActions response, String code) throws Exception {
        response.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value(code));
    }

    private ResultActions pay(String id, String key, String from, String amount, String date) throws Exception {
        return send(post("/api/v1/transactions/" + id + "/payments").header("Idempotency-Key", key),
                payment(from, amount, date));
    }

    private static Map<String, Object> payment(String from, String amount, String date) {
        return new TreeMap<>(Map.of("accountId", from, "amount", brl(amount), "paymentDate", date));
    }

    /** Corrige o primeiro pagamento da transação. */
    private ResultActions correct(String id, String from, String amount, String date, int version) throws Exception {
        return send(patch("/api/v1/payments/" + payments(id).getFirst()), correction(from, amount, date, version));
    }

    private static Map<String, Object> correction(String from, String amount, String date, int version) {
        Map<String, Object> correction = payment(from, amount, date);
        correction.put("version", version);
        return correction;
    }

    private ResultActions reverse(String payment) throws Exception {
        return send(post("/api/v1/payments/" + payment + "/reverse"), Map.of());
    }

    private List<String> payments(String id) throws Exception {
        return JsonPath.read(find(id).andReturn().getResponse().getContentAsString(), "$.payments[*].id");
    }

    private ResultActions update(String id, Map<String, Object> fields) throws Exception {
        return send(patch("/api/v1/transactions/" + id), fields);
    }

    private static int statusOf(ResultActions response) {
        return response.andReturn().getResponse().getStatus();
    }

    private ResultActions cancel(String id) throws Exception {
        return send(post("/api/v1/transactions/" + id + "/cancel"), Map.of());
    }

    private ResultActions find(String id) throws Exception {
        return send(get("/api/v1/transactions/" + id), Map.of()).andExpect(status().isOk());
    }

    private ResultActions list() throws Exception {
        return send(get("/api/v1/transactions"), Map.of()).andExpect(status().isOk());
    }

    /** Uma despesa de 3 de dezembro com este valor e os campos indicados trocados ou acrescentados. */
    private static Map<String, Object> fields(String amount, Object... changes) {
        Map<String, Object> fields = new TreeMap<>(Map.of("type", "EXPENSE", "title", "Mensalidade", "amount",
                brl(amount), "transactionDate", "2026-12-03"));
        for (int i = 0; i < changes.length; i += 2) {
            fields.put((String) changes[i], changes[i + 1]);
        }
        return fields;
    }

    private String transaction(String amount, Object... changes) throws Exception {
        return id(create(UUID.randomUUID().toString(), fields(amount, changes)).andExpect(status().isCreated()));
    }

    private ResultActions create(String key, Map<String, Object> fields) throws Exception {
        return send(post("/api/v1/transactions").header("Idempotency-Key", key), fields);
    }

    private String category(String type) throws Exception {
        return id(send(post("/api/v1/categories"), Map.of("name", UUID.randomUUID().toString(), "type", type))
                .andExpect(status().isCreated()));
    }

    private String account(String balance) throws Exception {
        return id(send(post("/api/v1/accounts").header("Idempotency-Key", UUID.randomUUID()),
                Map.of("name", "Conta fictícia", "type", "CHECKING", "currency", "BRL", "openingBalance", balance,
                        "openingDate", "2026-01-01")).andExpect(status().isCreated()));
    }

    private ResultActions archive(String id) throws Exception {
        return send(post("/api/v1/accounts/" + id + "/archive"), Map.of());
    }

    private String balance(String id) throws Exception {
        return JsonPath.read(send(get("/api/v1/accounts/" + id), Map.of()).andReturn().getResponse()
                .getContentAsString(), "$.balance.value");
    }

    /** Os postings dos pagamentos, sem os da abertura das contas. */
    private List<String> postings() {
        return jdbc.sql("""
                SELECT e.business_date || ' ' || p.side || ' ' || a.code || ' ' || p.amount::numeric(24, 2)
                FROM ledger_postings p JOIN journal_entries e ON e.id = p.journal_entry_id
                    JOIN ledger_accounts a ON a.id = p.ledger_account_id
                WHERE e.user_id = ? AND e.source_type = 'PAYMENT'
                """).params(owner).query(String.class).list();
    }

    private static Map<String, String> brl(String value) {
        return Map.of("value", value, "currency", "BRL");
    }

    private ResultActions send(MockHttpServletRequestBuilder request, Map<String, ?> body) throws Exception {
        // Sem csrf(): ele troca o repositório de tokens do contexto, que as outras classes também usam.
        return mockMvc.perform(request.with(user(owner.toString())).cookie(new Cookie("XSRF-TOKEN", "token-ficticio"))
                .header("X-XSRF-TOKEN", "token-ficticio").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    private static String id(ResultActions response) throws Exception {
        return JsonPath.read(response.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private UUID newOwner() {
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO users VALUES (?, ?, 'x', now(), now(), 0)").params(id, id + "@exemplo.test").update();
        return id;
    }
}
