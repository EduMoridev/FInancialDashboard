import type { components } from "./api/schema";

/** O texto vai direto ao Intl: passar por Number() perderia centavos em valores altos. */
export function formatMoney({ value, currency }: components["schemas"]["MoneyResponse"]) {
  return new Intl.NumberFormat("pt-BR", { style: "currency", currency }).format(value as `${number}`);
}

/** Data sem hora (AAAA-MM-DD). Em UTC, senão o Brasil mostraria o dia anterior. */
export function formatDate(date: string) {
  return new Intl.DateTimeFormat("pt-BR", { timeZone: "UTC" }).format(new Date(date));
}

/** Hoje em Brasília, no formato AAAA-MM-DD, que é o da Suécia. */
export function today() {
  return new Intl.DateTimeFormat("sv-SE", { timeZone: "America/Sao_Paulo" }).format(new Date());
}
