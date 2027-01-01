package com.finance.shared;

import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** Executa uma operação financeira uma única vez por chave enviada pelo cliente (FIN-014). */
@Component
public class Idempotency {

    private final JdbcClient jdbc;
    private final JsonMapper json;

    Idempotency(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    /**
     * Exige a transação da operação: se ela falhar, a chave volta a ficar livre.
     *
     * @param request tudo o que define o pedido, inclusive ids do caminho; só o hash é guardado
     * @param action grava a operação e devolve o id do registro criado
     * @return o id devolvido pela primeira execução
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public UUID once(UUID userId, String operation, String key, Object request, Supplier<UUID> action) {
        String hash = Sha256.hex(json.writeValueAsString(request));
        // Com dois pedidos simultâneos, o segundo espera aqui até o primeiro terminar.
        boolean first = jdbc.sql("""
                INSERT INTO idempotency_records (user_id, operation, idempotency_key, request_hash)
                VALUES (?, ?, ?, ?) ON CONFLICT DO NOTHING
                """).params(userId, operation, key, hash).update() == 1;
        if (first) {
            UUID result = action.get();
            jdbc.sql("""
                    UPDATE idempotency_records SET response_ref = ?
                    WHERE user_id = ? AND operation = ? AND idempotency_key = ?
                    """).params(result, userId, operation, key).update();
            return result;
        }
        Previous previous = jdbc.sql("""
                SELECT request_hash, response_ref FROM idempotency_records
                WHERE user_id = ? AND operation = ? AND idempotency_key = ?
                """).params(userId, operation, key).query(Previous.class).single();
        if (!previous.requestHash().equals(hash)) {
            throw new ApiException(HttpStatus.CONFLICT, "IDEMPOTENCY_KEY_REUSED",
                    "Esta chave de idempotência já foi usada com outro conteúdo.");
        }
        return previous.responseRef();
    }

    private record Previous(String requestHash, UUID responseRef) {
    }
}
