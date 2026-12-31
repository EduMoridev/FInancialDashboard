package com.finance.identity;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.security.Principal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/settings")
class SettingsController {

    private final IdleTimeout idleTimeout;

    SettingsController(IdleTimeout idleTimeout) {
        this.idleTimeout = idleTimeout;
    }

    @GetMapping
    Settings settings(Principal principal) {
        return new Settings(idleTimeout.minutes(principal.getName()));
    }

    @PatchMapping
    Settings change(@Valid @RequestBody Settings settings, Principal principal, HttpSession current) {
        idleTimeout.change(principal.getName(), settings.idleMinutes());
        // A sessão desta requisição é regravada no fim dela, com o valor que estiver em memória.
        current.setMaxInactiveInterval(settings.idleMinutes() * 60);
        return settings;
    }

    record Settings(@NotNull @Min(5) @Max(240) Integer idleMinutes) {
    }
}
