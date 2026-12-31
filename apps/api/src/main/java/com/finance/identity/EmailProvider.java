package com.finance.identity;

/** Envio de e-mail. Sem implementação ativa, a recuperação de senha fica desligada. */
interface EmailProvider {

    void send(String to, String subject, String text);
}
