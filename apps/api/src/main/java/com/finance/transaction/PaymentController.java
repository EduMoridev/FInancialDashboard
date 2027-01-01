package com.finance.transaction;

import com.finance.transaction.TransactionController.AmountRequest;
import com.finance.transaction.TransactionController.TransactionResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.security.Principal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Muda um pagamento já feito. As respostas trazem a transação dele. */
@RestController
@RequestMapping("/api/v1/payments/{id}")
class PaymentController {

    private final Transactions transactions;

    PaymentController(Transactions transactions) {
        this.transactions = transactions;
    }

    @PatchMapping
    TransactionResponse correct(@PathVariable UUID id, @Valid @RequestBody CorrectPaymentRequest request,
            Principal principal) {
        return transactions.correctPayment(userId(principal), id, request);
    }

    @PostMapping("/reverse")
    TransactionResponse reverse(@PathVariable UUID id, Principal principal) {
        return transactions.reversePayment(userId(principal), id);
    }

    private static UUID userId(Principal principal) {
        return UUID.fromString(principal.getName());
    }

    /** @param version a da transação, que também muda quando um pagamento muda */
    record CorrectPaymentRequest(@NotNull UUID accountId, @NotNull @Valid AmountRequest amount,
            @NotNull LocalDate paymentDate, @NotNull Long version) {
    }
}
