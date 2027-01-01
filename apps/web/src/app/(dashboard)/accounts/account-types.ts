import type { components } from "@/lib/api/schema";

export type AccountType = components["schemas"]["AccountResponse"]["type"];

export const accountTypes: Record<AccountType, string> = {
  CHECKING: "Conta corrente",
  SAVINGS: "Poupança",
  INVESTMENT: "Investimento",
};
