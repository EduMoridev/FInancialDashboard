package com.finance.account;

import com.finance.shared.MoneyResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/accounts")
class AccountController {

    private final Accounts accounts;

    AccountController(Accounts accounts) {
        this.accounts = accounts;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ResponseEntity<AccountResponse> open(@RequestHeader("Idempotency-Key") @NotBlank @Size(max = 255) String key,
            @Valid @RequestBody CreateAccountRequest request, Principal principal) {
        AccountResponse account = accounts.open(userId(principal), request, key);
        return ResponseEntity.created(URI.create("/api/v1/accounts/" + account.id())).body(account);
    }

    @GetMapping
    List<AccountResponse> list(Principal principal) {
        return accounts.list(userId(principal));
    }

    @GetMapping("/{id}")
    AccountResponse find(@PathVariable UUID id, Principal principal) {
        return accounts.find(userId(principal), id);
    }

    @PatchMapping("/{id}")
    AccountResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateAccountRequest request,
            Principal principal) {
        return accounts.update(userId(principal), id, request);
    }

    @PostMapping("/{id}/adjustments")
    AccountResponse adjust(@PathVariable UUID id,
            @RequestHeader("Idempotency-Key") @NotBlank @Size(max = 255) String key,
            @Valid @RequestBody AdjustBalanceRequest request, Principal principal) {
        return accounts.adjust(userId(principal), id, request, key);
    }

    @PostMapping("/{id}/archive")
    AccountResponse archive(@PathVariable UUID id, Principal principal) {
        return accounts.archive(userId(principal), id);
    }

    private static UUID userId(Principal principal) {
        return UUID.fromString(principal.getName());
    }

    record CreateAccountRequest(
            @NotBlank @Size(max = 100) @Pattern(regexp = "\\P{Cntrl}*") String name,
            @NotNull AccountType type,
            @NotNull @Pattern(regexp = "[A-Z]{3}") String currency,
            @NotNull @Pattern(regexp = "-?\\d{1,16}(\\.\\d{1,2})?") String openingBalance,
            @NotNull LocalDate openingDate) {
    }

    record UpdateAccountRequest(
            @NotBlank @Size(max = 100) @Pattern(regexp = "\\P{Cntrl}*") String name,
            @NotNull AccountType type,
            @NotNull Long version) {
    }

    /** @param balance saldo real da conta agora; o servidor lança a diferença */
    record AdjustBalanceRequest(
            @NotNull @Pattern(regexp = "-?\\d{1,16}(\\.\\d{1,2})?") String balance,
            @NotBlank @Size(max = 200) @Pattern(regexp = "\\P{Cntrl}*") String reason) {
    }

    record AccountResponse(@NotNull UUID id, @NotNull String name, @NotNull AccountType type,
            @NotNull MoneyResponse balance, @NotNull MoneyResponse openingBalance, @NotNull LocalDate openingDate,
            @NotNull long version, @NotNull boolean archived, LocalDate lastAdjustmentDate) {
    }
}
