package com.finance.transaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.finance.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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
class TransactionIT {

    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("America/Sao_Paulo"));

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private JsonMapper json;

    @Autowired
    private Transactions transactions;

    @Autowired
    private TransactionTemplate transaction;

    private UUID owner;

    @BeforeEach
    void startWithANewOwner() {
        owner = newOwner();
    }

    @Test
    void recordsACompleteTransactionWithoutTouchingTheLedger() throws Exception {
        String category = category("EXPENSE");
        String account = account();
        long entries = count("journal_entries");

        String id = id(create("completa", expense("title", "  Aluguel ", "dueDate", "2026-12-10", "categoryId", category,
                "defaultAccountId", account, "counterparty", "Imobiliária", "paymentMethod", "PIX", "description",
                "Linha 1\nLinha 2")).andExpect(status().isCreated()));

        find(id).andExpect(status().isOk())
                .andExpect(jsonPath("$.transaction.title").value("Aluguel")).andExpect(jsonPath("$.transaction.type").value("EXPENSE"))
                .andExpect(jsonPath("$.transaction.amount.value").value("1000.00")).andExpect(jsonPath("$.transaction.amount.currency").value("BRL"))
                .andExpect(jsonPath("$.transaction.transactionDate").value("2026-12-03"))
                .andExpect(jsonPath("$.transaction.dueDate").value("2026-12-10"))
                .andExpect(jsonPath("$.transaction.categoryId").value(category)).andExpect(jsonPath("$.transaction.defaultAccountId").value(account))
                .andExpect(jsonPath("$.transaction.counterparty").value("Imobiliária"))
                .andExpect(jsonPath("$.transaction.paymentMethod").value("PIX"))
                .andExpect(jsonPath("$.transaction.description").value("Linha 1\nLinha 2"))
                .andExpect(jsonPath("$.transaction.paymentStatus").value("PENDING")).andExpect(jsonPath("$.transaction.version").value(0));
        assertThat(count("journal_entries")).isEqualTo(entries);
    }

    @Test
    void optionalFieldsMayBeMissingOrBlank() throws Exception {
        create("minima", expense("counterparty", "  ", "description", "")).andExpect(status().isCreated())
                .andExpect(header().exists("Location")).andExpect(jsonPath("$.counterparty").isEmpty())
                .andExpect(jsonPath("$.description").isEmpty()).andExpect(jsonPath("$.categoryId").isEmpty())
                .andExpect(jsonPath("$.dueDate").isEmpty());
    }

    @Test
    void repeatingTheKeyCreatesOnlyOne() throws Exception {
        String first = id(create("mesma", expense()).andExpect(status().isCreated()));
        assertThat(id(create("mesma", expense()).andExpect(status().isCreated()))).isEqualTo(first);
        create("mesma", expense("title", "Outra")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
        list("").andExpect(jsonPath("$.totalElements").value(1));
    }

    /** As datas são dias a partir de hoje; sem vencimento, a última coluna fica vazia. */
    @ParameterizedTest
    @CsvSource({"OPEN,0,", "OPEN,-400,", "OPEN,0,0", "OPEN,-10,5", "SCHEDULED,1,", "SCHEDULED,1,30", "OVERDUE,-10,-1",
            "OVERDUE,5,-1"})
    void theScheduleComesFromTheDates(String expected, int date, Integer due) throws Exception {
        String id = id(create("prazo", expense("transactionDate", TODAY.plusDays(date).toString(), "dueDate",
                due == null ? null : TODAY.plusDays(due).toString()))
                .andExpect(jsonPath("$.scheduleStatus").value(expected)));

        cancel(id).andExpect(jsonPath("$.scheduleStatus").value("CLOSED"));
    }

    @Test
    void listsFromTheNewestDateInPages() throws Exception {
        create("a", expense("title", "Antiga", "transactionDate", "2026-01-01"));
        create("b", expense("title", "Recente", "transactionDate", "2026-03-01"));
        create("c", expense("title", "Mesmo dia, depois", "transactionDate", "2026-03-01"));

        list("?size=2").andExpect(jsonPath("$.items[*].title").value(contains("Mesmo dia, depois", "Recente")))
                .andExpect(jsonPath("$.page").value(0)).andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3)).andExpect(jsonPath("$.totalPages").value(2));
        list("?size=2&page=1").andExpect(jsonPath("$.items[*].title").value(contains("Antiga")));
        list("?page=2147483647&size=100").andExpect(jsonPath("$.items.length()").value(0));
        list("").andExpect(jsonPath("$.size").value(25));
        for (String wrong : new String[] {"?size=0", "?size=101", "?page=-1", "?page=x"}) {
            send(get("/api/v1/transactions" + wrong), "").andExpect(status().isBadRequest());
        }
    }

    @Test
    void editsEveryFieldWithTheCurrentVersion() throws Exception {
        String id = id(create("editar", expense("dueDate", "2026-12-10", "paymentMethod", "PIX")));

        Map<String, Object> income = expense("type", "INCOME", "title", "Reembolso", "amount", brl("0.01"),
                "categoryId", category("INCOME"), "version", 0);
        update(id, income).andExpect(status().isOk()).andExpect(jsonPath("$.type").value("INCOME"))
                .andExpect(jsonPath("$.title").value("Reembolso")).andExpect(jsonPath("$.amount.value").value("0.01"))
                .andExpect(jsonPath("$.dueDate").isEmpty()).andExpect(jsonPath("$.paymentMethod").isEmpty())
                .andExpect(jsonPath("$.version").value(1));
        update(id, income).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));
        update(id, expense()).andExpect(status().isBadRequest());
    }

    @Test
    void refusesCategoriesAndAccountsThatCannotBeChosen() throws Exception {
        String archivedCategory = category("EXPENSE");
        archiveCategory(archivedCategory);
        String archivedAccount = account();
        archiveAccount(archivedAccount);
        String id = id(create("valida", expense()));

        for (String wrong : new String[] {category("INCOME"), archivedCategory, UUID.randomUUID().toString()}) {
            create("categoria", expense("categoryId", wrong)).andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.code").value("INVALID_CATEGORY"));
            update(id, expense("categoryId", wrong, "version", 0)).andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.code").value("INVALID_CATEGORY"));
        }
        for (String wrong : new String[] {archivedAccount, UUID.randomUUID().toString()}) {
            create("conta", expense("defaultAccountId", wrong)).andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.code").value("INVALID_ACCOUNT"));
            update(id, expense("defaultAccountId", wrong, "version", 0)).andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.code").value("INVALID_ACCOUNT"));
        }
    }

    @Test
    void whatWasArchivedLaterDoesNotBlockTheOtherFields() throws Exception {
        String category = category("EXPENSE");
        String account = account();
        String id = id(create("antiga", expense("categoryId", category, "defaultAccountId", account)));
        archiveCategory(category);
        archiveAccount(account);

        update(id, expense("title", "Corrigida", "categoryId", category, "defaultAccountId", account, "version", 0))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Corrigida"))
                .andExpect(jsonPath("$.categoryId").value(category));
        update(id, expense("type", "INCOME", "categoryId", category, "version", 1))
                .andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("INVALID_CATEGORY"));
    }

    @Test
    void cancelsOnceAndThenRefusesChanges() throws Exception {
        String id = id(create("cancelar", expense()));
        for (int attempt = 0; attempt < 2; attempt++) {
            cancel(id).andExpect(status().isOk()).andExpect(jsonPath("$.paymentStatus").value("CANCELLED"))
                    .andExpect(jsonPath("$.version").value(1));
        }
        update(id, expense("version", 1)).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("TRANSACTION_CANCELLED"));
    }

    @Test
    void anEditDuringTheCancellationIsRefused() throws Exception {
        String id = id(create("disputa", expense()));

        try (ExecutorService pool = Executors.newSingleThreadExecutor()) {
            Future<String> edit = transaction.execute(status -> {
                transactions.cancel(owner, UUID.fromString(id));
                Future<String> sent = pool.submit(() -> update(id, expense("title", "Tarde demais", "version", 0))
                        .andReturn().getResponse().getContentAsString());
                // O Awaitility consulta em outra thread, fora desta transação.
                await().until(() -> jdbc.sql("""
                        SELECT count(*) FROM pg_stat_activity
                        WHERE datname = current_database() AND wait_event_type = 'Lock'
                        """).query(Integer.class).single() == 1);
                return sent;
            });
            assertThat(edit.get()).contains("TRANSACTION_CANCELLED");
        }
    }

    @Test
    void anotherOwnersTransactionsAreInvisible() throws Exception {
        String category = category("EXPENSE");
        String account = account();
        String id = id(create("minha", expense("categoryId", category)));
        UUID first = owner;
        owner = newOwner();

        list("").andExpect(jsonPath("$.totalElements").value(0)).andExpect(jsonPath("$.items.length()").value(0));
        find(id).andExpect(status().isNotFound());
        update(id, expense("version", 0)).andExpect(status().isNotFound());
        cancel(id).andExpect(status().isNotFound());
        create("a", expense("categoryId", category)).andExpect(jsonPath("$.code").value("INVALID_CATEGORY"));
        create("b", expense("defaultAccountId", account)).andExpect(jsonPath("$.code").value("INVALID_ACCOUNT"));

        owner = first;
        find(id).andExpect(jsonPath("$.transaction.paymentStatus").value("PENDING"))
                .andExpect(jsonPath("$.transaction.version").value(0));
    }

    @Test
    void refusesOtherCurrenciesAndDatesOutOfRange() throws Exception {
        create("dolar", expense("amount", Map.of("value", "10.00", "currency", "USD")))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("CURRENCY_NOT_SUPPORTED"));
        for (Map<String, Object> wrong : new Map[] {expense("transactionDate", "1899-12-31"),
                expense("transactionDate", "2101-01-01"), expense("dueDate", "9999-01-01")}) {
            create("data", wrong).andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.code").value("INVALID_DATE"));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.00", "-1.00", "1.001", "1,00", "1e3", "1234567890123", ""})
    void refusesAmountsThatAreNotPositiveCents(String value) throws Exception {
        create("valor", expense("amount", brl(value))).andExpect(status().isBadRequest());
    }

    @Test
    void refusesMissingFieldsAndTextsOverTheLimit() throws Exception {
        for (String field : new String[] {"title", "type", "amount", "transactionDate"}) {
            create("falta", expense(field, null)).andExpect(status().isBadRequest());
        }
        for (Map<String, Object> wrong : new Map[] {expense("title", " "), expense("title", "a".repeat(151)),
                expense("title", "Quebra\nde linha"), expense("counterparty", "a".repeat(151)),
                expense("description", "a".repeat(2001)), expense("description", "nulo\0"),
                expense("paymentMethod", "CREDIT_CARD"), expense("transactionDate", "2026-02-30")}) {
            create("limite", wrong).andExpect(status().isBadRequest());
        }
        send(post("/api/v1/transactions"), json.writeValueAsString(expense())).andExpect(status().isBadRequest());
    }

    @Test
    void requiresASession() throws Exception {
        mockMvc.perform(get("/api/v1/transactions")).andExpect(status().isUnauthorized());
    }

    /** Uma despesa válida, com os campos indicados trocados ou acrescentados. */
    private static Map<String, Object> expense(Object... changes) {
        Map<String, Object> fields = new TreeMap<>(Map.of("type", "EXPENSE", "title", "Mensalidade", "amount",
                brl("1000.00"), "transactionDate", "2026-12-03"));
        for (int i = 0; i < changes.length; i += 2) {
            fields.put((String) changes[i], changes[i + 1]);
        }
        return fields;
    }

    private static Map<String, String> brl(String value) {
        return Map.of("value", value, "currency", "BRL");
    }

    private ResultActions create(String key, Map<String, Object> fields) throws Exception {
        return send(post("/api/v1/transactions").header("Idempotency-Key", key), json.writeValueAsString(fields));
    }

    private ResultActions update(String id, Map<String, Object> fields) throws Exception {
        return send(patch("/api/v1/transactions/" + id), json.writeValueAsString(fields));
    }

    private ResultActions cancel(String id) throws Exception {
        return send(post("/api/v1/transactions/" + id + "/cancel"), "");
    }

    private ResultActions find(String id) throws Exception {
        return send(get("/api/v1/transactions/" + id), "");
    }

    private ResultActions list(String query) throws Exception {
        return send(get("/api/v1/transactions" + query), "").andExpect(status().isOk());
    }

    private String category(String type) throws Exception {
        return id(send(post("/api/v1/categories"), json.writeValueAsString(
                Map.of("name", UUID.randomUUID().toString(), "type", type))).andExpect(status().isCreated()));
    }

    private void archiveCategory(String id) throws Exception {
        send(delete("/api/v1/categories/" + id), "").andExpect(status().isNoContent());
    }

    private String account() throws Exception {
        return id(send(post("/api/v1/accounts").header("Idempotency-Key", UUID.randomUUID()), """
                {"name":"Conta fictícia","type":"CHECKING","currency":"BRL","openingBalance":"0","openingDate":"2026-01-01"}
                """).andExpect(status().isCreated()));
    }

    private void archiveAccount(String id) throws Exception {
        send(post("/api/v1/accounts/" + id + "/archive"), "").andExpect(status().isOk());
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        // Sem csrf(): ele troca o repositório de tokens do contexto, que as outras classes também usam.
        return mockMvc.perform(request.with(user(owner.toString())).cookie(new Cookie("XSRF-TOKEN", "token-ficticio"))
                .header("X-XSRF-TOKEN", "token-ficticio").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private long count(String table) {
        return jdbc.sql("SELECT count(*) FROM " + table + " WHERE user_id = ?").params(owner).query(Long.class).single();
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
