package com.finance;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class FinanceModulesTest {

    @Test
    void moduleBoundariesAreRespected() {
        ApplicationModules.of(FinanceApplication.class).verify();
    }
}
