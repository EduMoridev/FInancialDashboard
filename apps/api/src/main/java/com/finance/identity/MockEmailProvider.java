package com.finance.identity;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** MOCK de desenvolvimento: escreve o e-mail no log em vez de enviar. */
@Component
@Profile("local & !gmail")
class MockEmailProvider implements EmailProvider {

    private static final Logger log = LoggerFactory.getLogger(MockEmailProvider.class);

    @Override
    public void send(String to, String subject, String text) {
        log.info("E-mail simulado, não enviado. Assunto: {}\n{}", subject, text);
    }
}
