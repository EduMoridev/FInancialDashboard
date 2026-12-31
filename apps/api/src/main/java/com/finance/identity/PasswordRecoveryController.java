package com.finance.identity;

import com.finance.shared.ApiException;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
class PasswordRecoveryController {

    private final PasswordRecovery recovery;
    private final LoginThrottle throttle;

    PasswordRecoveryController(PasswordRecovery recovery, LoginThrottle throttle) {
        this.recovery = recovery;
        this.throttle = throttle;
    }

    /** Público: a tela de login só oferece a recuperação quando há como enviar e-mail. */
    @GetMapping("/forgot-password")
    RecoveryStatus recoveryStatus() {
        return new RecoveryStatus(recovery.isEnabled());
    }

    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Pedido recebido; não informa se a conta existe")
    @ApiResponse(responseCode = "404", description = "Envio de e-mail não configurado")
    @ApiResponse(responseCode = "429", description = "Muitos pedidos; ver Retry-After")
    void forgotPassword(@Valid @RequestBody RecoveryRequest request) {
        if (!recovery.isEnabled()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Recuperação de senha não configurada.");
        }
        String email = UserAccount.normalizeEmail(request.email());
        // Limite único, sem considerar a origem: trocar de IP não permite encher a caixa de entrada do proprietário.
        throttle.registerAttempt(email, "forgot-password");
        recovery.sendLink(email);
    }

    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Senha trocada e sessões encerradas")
    @ApiResponse(responseCode = "400", description = "Senha fora do tamanho ou link inválido (INVALID_RESET_TOKEN)")
    void resetPassword(@Valid @RequestBody NewPassword request) {
        recovery.reset(request.token(), request.password());
    }

    record RecoveryStatus(@NotNull boolean enabled) {
    }

    record RecoveryRequest(@NotBlank @Size(max = 255) String email) {
    }

    record NewPassword(@NotBlank @Size(max = 100) String token, @NotNull @Size(min = 12, max = 128) String password) {

        /** O Spring registra o corpo em DEBUG; token e senha não podem aparecer. */
        @Override
        public String toString() {
            return "NewPassword[***]";
        }
    }
}
