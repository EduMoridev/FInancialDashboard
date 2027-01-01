package com.finance.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.finance.IntegrationTest;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

/** Cada chamada usa uma transação de verdade: a garantia depende do commit. */
@IntegrationTest
class IdempotencyIT {

    private static final Request REQUEST = new Request("Mercado", new BigDecimal("10.00"));

    @Autowired
    private Idempotency idempotency;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private TransactionTemplate transaction;

    private final AtomicInteger executions = new AtomicInteger();

    private UUID owner;

    @BeforeEach
    void startWithANewOwner() {
        owner = newOwner();
    }

    @Test
    void repeatingReturnsTheFirstResult() {
        UUID first = once(owner, "payment", "key", REQUEST, this::execute);
        UUID repeated = once(owner, "payment", "key", new Request("Mercado", new BigDecimal("10.00")), this::execute);

        assertThat(repeated).isEqualTo(first);
        assertThat(executions).hasValue(1);
    }

    @Test
    void sameKeyWithOtherContentIsAConflict() {
        once(owner, "payment", "key", REQUEST, this::execute);

        assertThatThrownBy(() -> once(owner, "payment", "key", new Request("Mercado", new BigDecimal("10.01")), this::execute))
                .isInstanceOfSatisfying(ApiException.class, ex -> {
                    assertThat(ex.getStatusCode().value()).isEqualTo(409);
                    assertThat(ex.getBody().getProperties()).containsEntry("code", "IDEMPOTENCY_KEY_REUSED");
                });
        assertThat(executions).hasValue(1);
    }

    @Test
    void theKeyBelongsToTheUserAndTheOperation() {
        once(owner, "payment", "key", REQUEST, this::execute);
        once(owner, "transfer", "key", REQUEST, this::execute);
        once(newOwner(), "payment", "key", REQUEST, this::execute);

        assertThat(executions).hasValue(3);
    }

    @Test
    void aFailedOperationCanBeRepeated() {
        assertThatThrownBy(() -> once(owner, "payment", "key", REQUEST, () -> {
            throw new IllegalStateException("falha na operação");
        })).hasMessage("falha na operação");

        once(owner, "payment", "key", REQUEST, this::execute);

        assertThat(executions).hasValue(1);
    }

    @Test
    void simultaneousRequestsExecuteOnce() throws Exception {
        CyclicBarrier start = new CyclicBarrier(2);
        Callable<UUID> request = () -> {
            start.await();
            return once(owner, "payment", "key", REQUEST, () -> {
                pause();
                return execute();
            });
        };
        try (ExecutorService threads = Executors.newFixedThreadPool(2)) {
            List<Future<UUID>> results = threads.invokeAll(List.of(request, request));
            assertThat(results.get(0).get()).isEqualTo(results.get(1).get());
        }
        assertThat(executions).hasValue(1);
    }

    @Test
    void onlyWorksInsideTheTransactionOfTheOperation() {
        assertThatThrownBy(() -> idempotency.once(owner, "payment", "key", REQUEST, this::execute))
                .isInstanceOf(IllegalTransactionStateException.class);
    }

    private UUID once(UUID user, String operation, String key, Object request, Supplier<UUID> action) {
        return transaction.execute(status -> idempotency.once(user, operation, key, request, action));
    }

    private UUID execute() {
        executions.incrementAndGet();
        return UUID.randomUUID();
    }

    /** Dá tempo para o segundo pedido chegar enquanto o primeiro ainda não terminou. */
    private static void pause() {
        try {
            Thread.sleep(300);
        } catch (InterruptedException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private UUID newOwner() {
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO users VALUES (?, ?, 'x', now(), now(), 0)").params(id, id + "@exemplo.test").update();
        return id;
    }

    private record Request(String description, BigDecimal amount) {
    }
}
