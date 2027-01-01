import type { components } from "@/lib/api/schema";
import type { Category } from "../categories/category-types";

export type Transaction = components["schemas"]["TransactionResponse"];
export type PaymentMethod = NonNullable<Transaction["paymentMethod"]>;

export const paymentMethods: Record<PaymentMethod, string> = {
  PIX: "PIX",
  CASH: "Dinheiro",
  DEBIT_CARD: "Cartão de débito",
  BOLETO: "Boleto",
  BANK_TRANSFER: "Transferência bancária",
  OTHER: "Outra",
};

/** Sem pagamentos ainda, só o cancelamento encerra uma transação. */
export const statusLabels: Record<Transaction["scheduleStatus"], string> = {
  SCHEDULED: "Agendada",
  OPEN: "Pendente",
  OVERDUE: "Atrasada",
  CLOSED: "Cancelada",
};

/** "Alimentação › Mercado": sozinho, o nome da subcategoria pode se repetir. */
export function categoryLabel(categories: Category[], id?: string): string | undefined {
  const category = categories.find((other) => other.id === id);
  const parent = categories.find((other) => other.id === category?.parentId);
  return parent ? `${parent.name} › ${category!.name}` : category?.name;
}
