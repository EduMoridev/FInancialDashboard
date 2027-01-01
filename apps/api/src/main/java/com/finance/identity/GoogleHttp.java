package com.finance.identity;

import java.time.Duration;
import org.springframework.http.client.JdkClientHttpRequestFactory;

final class GoogleHttp {

    private GoogleHttp() {
    }

    /** Nem o Spring nem o JDK limitam a espera: poucas chamadas presas ocupariam todas as threads da API. */
    static JdkClientHttpRequestFactory withTimeout() {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(Duration.ofSeconds(15));
        return factory;
    }
}
