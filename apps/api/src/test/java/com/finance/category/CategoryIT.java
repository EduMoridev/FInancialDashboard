package com.finance.category;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.finance.IntegrationTest;
import com.finance.category.CategoryController.UpdateCategoryRequest;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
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

@IntegrationTest
class CategoryIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private Categories categories;

    @Autowired
    private TransactionTemplate transaction;

    private UUID owner;

    @BeforeEach
    void startWithANewOwner() {
        owner = newOwner();
    }

    @Test
    void createsCategoriesInTwoLevelsAndListsThemByName() throws Exception {
        String home = id(create("Moradia", "EXPENSE", null).andExpect(status().isCreated())
                .andExpect(jsonPath("$.parentId").isEmpty()).andExpect(jsonPath("$.version").value(0)));
        create("  aluguel ", "EXPENSE", home).andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("aluguel")).andExpect(jsonPath("$.parentId").value(home));
        create("Salário", "INCOME", null).andExpect(status().isCreated());

        list().andExpect(jsonPath("$[*].name").value(contains("aluguel", "Moradia", "Salário")))
                .andExpect(jsonPath("$[*].type").value(contains("EXPENSE", "EXPENSE", "INCOME")));
    }

    @Test
    void namesAreUniqueOnlyAmongActiveCategoriesOfTheSamePlace() throws Exception {
        String leisure = id(create("Lazer", "EXPENSE", null));
        String travel = id(create("Viagens", "EXPENSE", null));
        for (String repeated : new String[] {"Lazer", "LAZER", " lazer "}) {
            create(repeated, "EXPENSE", null).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("CATEGORY_NAME_TAKEN"));
        }
        update(travel, "lazer", null, 0).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CATEGORY_NAME_TAKEN"));

        create("Lazer", "INCOME", null).andExpect(status().isCreated());
        create("Lazer", "EXPENSE", travel).andExpect(status().isCreated());
        create("lazer", "EXPENSE", travel).andExpect(status().isConflict());

        archive(leisure).andExpect(status().isNoContent());
        create("Lazer", "EXPENSE", null).andExpect(status().isCreated());
    }

    @Test
    void renamesAndMovesWithTheCurrentVersion() throws Exception {
        String food = id(create("Alimentação", "EXPENSE", null));
        String market = id(create("Mercado", "EXPENSE", null));

        update(market, "Supermercado", food, 0).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Supermercado")).andExpect(jsonPath("$.parentId").value(food))
                .andExpect(jsonPath("$.version").value(1));
        update(market, "Atrasado", food, 0).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));
        update(market, "Supermercado", null, 1).andExpect(status().isOk())
                .andExpect(jsonPath("$.parentId").isEmpty());
    }

    @Test
    void refusesEveryParentThatBreaksTheTree() throws Exception {
        String food = id(create("Alimentação", "EXPENSE", null));
        String market = id(create("Mercado", "EXPENSE", food));
        String home = id(create("Moradia", "EXPENSE", null));
        String salary = id(create("Salário", "INCOME", null));
        String archived = id(create("Antiga", "EXPENSE", null));
        archive(archived);

        for (String parent : new String[] {market, salary, archived, UUID.randomUUID().toString()}) {
            create("Nova", "EXPENSE", parent).andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.code").value("INVALID_PARENT"));
            update(home, "Moradia", parent, 0).andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.code").value("INVALID_PARENT"));
        }
        // Dentro dela mesma, dentro da própria subcategoria e levando a subcategoria para um terceiro nível.
        for (String parent : new String[] {food, market, home}) {
            update(food, "Alimentação", parent, 0).andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.code").value("INVALID_PARENT"));
        }
        archive(market).andExpect(status().isNoContent());
        update(food, "Alimentação", home, 0).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("INVALID_PARENT"));
    }

    @Test
    void archivesOnlyWithoutActiveSubcategoriesAndThenRefusesChanges() throws Exception {
        String food = id(create("Alimentação", "EXPENSE", null));
        String market = id(create("Mercado", "EXPENSE", food));
        archive(food).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("CATEGORY_HAS_CHILDREN"));

        archive(market).andExpect(status().isNoContent());
        for (int attempt = 0; attempt < 2; attempt++) {
            archive(food).andExpect(status().isNoContent());
        }

        update(food, "Outro nome", null, 1).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("CATEGORY_ARCHIVED"));
        list().andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[*].archived").value(everyItem(
                        is(true))));
    }

    @Test
    void anotherOwnersCategoriesAreInvisible() throws Exception {
        String food = id(create("Alimentação", "EXPENSE", null));
        UUID first = owner;
        owner = newOwner();

        list().andExpect(jsonPath("$.length()").value(0));
        create("Mercado", "EXPENSE", food).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("INVALID_PARENT"));
        update(food, "Invasor", null, 0).andExpect(status().isNotFound());
        archive(food).andExpect(status().isNotFound());

        owner = first;
        list().andExpect(jsonPath("$[0].name").value("Alimentação")).andExpect(jsonPath("$[0].archived").value(false));
    }

    @Test
    void crossedMovesDoNotCreateACycle() throws Exception {
        String first = id(create("Primeira", "EXPENSE", null));
        String second = id(create("Segunda", "EXPENSE", null));

        String refused = whileChanging(
                () -> categories.update(owner, UUID.fromString(first),
                        new UpdateCategoryRequest("Primeira", UUID.fromString(second), 0L)),
                () -> update(second, "Segunda", first, 0));

        assertThat(refused).contains("INVALID_PARENT");
    }

    @Test
    void aSubcategoryCreatedDuringTheArchivingIsRefused() throws Exception {
        String food = id(create("Alimentação", "EXPENSE", null));

        String refused = whileChanging(() -> categories.archive(owner, UUID.fromString(food)),
                () -> create("Mercado", "EXPENSE", food));

        assertThat(refused).contains("INVALID_PARENT");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"type\":\"EXPENSE\"}", "{\"name\":\" \",\"type\":\"EXPENSE\"}", "{\"name\":\"Sem tipo\"}",
            "{\"name\":\"Tipo errado\",\"type\":\"ASSET\"}", "{\"name\":\"Quebra\\nde linha\",\"type\":\"EXPENSE\"}",
            "{\"name\":\"Mãe errada\",\"type\":\"EXPENSE\",\"parentId\":\"abc\"}"})
    void refusesMalformedCategories(String body) throws Exception {
        send(post("/api/v1/categories"), body).andExpect(status().isBadRequest());
    }

    @Test
    void refusesNamesOverTheLimitAndEditsWithoutVersion() throws Exception {
        create("a".repeat(101), "EXPENSE", null).andExpect(status().isBadRequest());
        String longest = id(create("a".repeat(100), "EXPENSE", null).andExpect(status().isCreated()));
        send(patch("/api/v1/categories/" + longest), "{\"name\":\"Sem versão\"}").andExpect(status().isBadRequest());
    }

    @Test
    void requiresASession() throws Exception {
        mockMvc.perform(get("/api/v1/categories")).andExpect(status().isUnauthorized());
    }

    /** Envia o pedido com a mudança ainda sem commit, espera ele parar na trava e devolve a resposta. */
    private String whileChanging(Runnable change, Callable<ResultActions> request) throws Exception {
        try (ExecutorService pool = Executors.newSingleThreadExecutor()) {
            Future<String> response = transaction.execute(status -> {
                change.run();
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

    private ResultActions create(String name, String type, String parent) throws Exception {
        return send(post("/api/v1/categories"), """
                {"name":"%s","type":"%s","parentId":%s}
                """.formatted(name, type, quoted(parent)));
    }

    private ResultActions update(String id, String name, String parent, long version) throws Exception {
        return send(patch("/api/v1/categories/" + id), """
                {"name":"%s","parentId":%s,"version":%d}
                """.formatted(name, quoted(parent), version));
    }

    private ResultActions archive(String id) throws Exception {
        return send(delete("/api/v1/categories/" + id), "");
    }

    private ResultActions list() throws Exception {
        return mockMvc.perform(get("/api/v1/categories").with(user(owner.toString()))).andExpect(status().isOk());
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        // Sem csrf(): ele troca o repositório de tokens do contexto, que as outras classes também usam.
        return mockMvc.perform(request.with(user(owner.toString())).cookie(new Cookie("XSRF-TOKEN", "token-ficticio"))
                .header("X-XSRF-TOKEN", "token-ficticio").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String quoted(String id) {
        return id == null ? "null" : '"' + id + '"';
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
