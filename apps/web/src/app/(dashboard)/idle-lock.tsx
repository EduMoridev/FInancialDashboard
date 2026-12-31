"use client";

import { useEffect } from "react";

// Compartilhado entre abas: recarregar uma delas renovaria a sessão que a outra deveria deixar expirar.
const storageKey = "last-activity";

/**
 * Tira os dados da tela quando o tempo sem uso termina. Basta recarregar: a sessão já expirou no servidor e a página
 * leva ao login.
 */
export function IdleLock({ minutes }: { minutes: number }) {
  useEffect(() => {
    const touch = () => localStorage.setItem(storageKey, String(Date.now()));
    // Os 5 s cobrem a diferença entre o clique e o último acesso registrado pelo servidor.
    const expired = () => Date.now() - Number(localStorage.getItem(storageKey)) > minutes * 60_000 + 5_000;
    const check = () => {
      if (expired()) {
        location.reload();
      }
    };
    // Verifica antes de renovar: ao voltar da suspensão, o primeiro movimento não pode reabrir a tela.
    // shortcut: uso sem requisições não renova a sessão no servidor; revisar quando houver formulários longos.
    const active = () => {
      if (expired()) {
        location.reload();
      } else {
        touch();
      }
    };
    touch();
    const events = ["pointerdown", "pointermove", "keydown", "scroll"];
    events.forEach((event) => window.addEventListener(event, active, { passive: true }));
    document.addEventListener("visibilitychange", check);
    const timer = setInterval(check, 15_000);
    return () => {
      events.forEach((event) => window.removeEventListener(event, active));
      document.removeEventListener("visibilitychange", check);
      clearInterval(timer);
    };
  }, [minutes]);

  return null;
}
