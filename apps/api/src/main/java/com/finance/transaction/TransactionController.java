package com.finance.transaction;

import com.finance.category.CategoryType;
import com.finance.shared.MoneyResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.groups.Default;
import java.net.URI;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/transactions")
class TransactionController {

    private final Transactions transactions;

    TransactionController(Transactions transactions) {
        this.transactions = transactions;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ResponseEntity<TransactionResponse> create(
            @RequestHeader("Idempotency-Key") @NotBlank @Size(max = 255) String key,
            @Valid @RequestBody TransactionRequest request, Principal principal) {
        TransactionResponse transaction = transactions.create(userId(principal), request, key);
        return ResponseEntity.created(URI.create("/api/v1/transactions/" + transaction.id())).body(transaction);
    }

    @GetMapping
    TransactionPage list(@RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "25") @Min(1) @Max(100) int size, Principal principal) {
        return transactions.list(userId(principal), page, size);
    }

    @GetMapping("/{id}")
    TransactionDetails find(@PathVariable UUID id, Principal principal) {
        return transactions.details(userId(principal), id);
    }

    @PatchMapping("/{id}")
    TransactionResponse update(@PathVariable UUID id,
            @Validated({Default.class, Edition.class}) @RequestBody TransactionRequest request, Principal principal) {
        return transactions.update(userId(principal), id, request);
    }

    @PostMapping("/{id}/cancel")
    TransactionResponse cancel(@PathVariable UUID id, Principal principal) {
        return transactions.cancel(userId(principal), id);
    }

    @PostMapping("/{id}/payments")
    TransactionResponse pay(@PathVariable UUID id,
            @RequestHeader("Idempotency-Key") @NotBlank @Size(max = 255) String key,
            @Valid @RequestBody PaymentRequest request, Principal principal) {
        return transactions.pay(userId(principal), id, request, key);
    }

    private static UUID userId(Principal principal) {
        return UUID.fromString(principal.getName());
    }

    /** Regras que só valem para a edição. */
    interface Edition {
    }

    /**
     * Cadastro e edição enviam todos os campos; o que faltar fica vazio.
     *
     * @param version obrigatória na edição e ignorada no cadastro
     * @param payment só no cadastro, para o que já foi pago por inteiro
     */
    record TransactionRequest(
            @NotNull CategoryType type,
            @NotBlank @Size(max = 150) @Pattern(regexp = "\\P{Cntrl}*") String title,
            @NotNull @Valid AmountRequest amount,
            @NotNull LocalDate transactionDate,
            LocalDate dueDate,
            UUID categoryId,
            UUID defaultAccountId,
            @Size(max = 150) @Pattern(regexp = "\\P{Cntrl}*") String counterparty,
            PaymentMethod paymentMethod,
            @Size(max = 2000) @Pattern(regexp = "[\\P{Cntrl}\\r\\n\\t]*") String description,
            @NotNull(groups = Edition.class) Long version,
            @Null(groups = Edition.class) @Valid FullPayment payment) {
    }

    record FullPayment(@NotNull UUID accountId, @NotNull LocalDate paymentDate) {
    }

    /** Bem abaixo do limite do banco: assim, alguns valores digitados errado não estouram o saldo de uma conta. */
    record AmountRequest(
            @NotNull @Pattern(regexp = "\\d{1,12}(\\.\\d{1,2})?") @DecimalMin("0.01") String value,
            @NotNull @Pattern(regexp = "[A-Z]{3}") String currency) {
    }

    record PaymentRequest(@NotNull UUID accountId, @NotNull @Valid AmountRequest amount,
            @NotNull LocalDate paymentDate) {
    }

    record TransactionResponse(@NotNull UUID id, @NotNull CategoryType type, @NotNull String title,
            @NotNull MoneyResponse amount, @NotNull MoneyResponse paidAmount, @NotNull MoneyResponse remainingAmount,
            @NotNull LocalDate transactionDate, LocalDate dueDate, UUID categoryId,
            UUID defaultAccountId, String counterparty, PaymentMethod paymentMethod, String description,
            @NotNull PaymentStatus paymentStatus, @NotNull ScheduleStatus scheduleStatus, @NotNull long version) {
    }

    /** @param payments todos, inclusive os estornados */
    record TransactionDetails(@NotNull TransactionResponse transaction, @NotNull List<PaymentResponse> payments) {
    }

    record PaymentResponse(@NotNull UUID id, @NotNull UUID accountId, @NotNull MoneyResponse amount,
            @NotNull LocalDate paymentDate, @NotNull boolean reversed) {
    }

    record TransactionPage(@NotNull List<TransactionResponse> items, @NotNull int page, @NotNull int size,
            @NotNull long totalElements, @NotNull long totalPages) {
    }
}
