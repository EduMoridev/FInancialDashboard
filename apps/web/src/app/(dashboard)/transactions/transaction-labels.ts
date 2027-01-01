import type { components } from "@/lib/api/schema";
import { formatMoney } from "@/lib/format";
import type { Category } from "../categories/category-types";

export type Transaction = components["schemas"]["TransactionResponse"];
export type Payment = components["schemas"]["PaymentResponse"];
export type Account = components["schemas"]["AccountResponse"];
export type PaymentMethod = NonNullable<Transaction["paymentMethod"]>;

export const changedElsewhere = "A transação mudou em outra aba. Os campos agora mostram os dados atuais.";

export const paymentMethods: Record<PaymentMethod, string> = {
  PIX: "PIX",
  CASH: "Dinheiro",
  DEBIT_CARD: "Cartão de débito",
  BOLETO: "Boleto",
  BANK_TRANSFER: "Transferência bancária",
  OTHER: "Outra",
};

const scheduleLabels: Record<Transaction["scheduleStatus"], string> = {
  SCHEDULED: "Agendada",
  OPEN: "Pendente",
  OVERDUE: "Atrasada",
  CLOSED: "Encerrada",
};

export function describeStatus({ type, paymentStatus, scheduleStatus, remainingAmount }: Transaction) {
  switch (paymentStatus) {
    case "CANCELLED":
      return "Cancelada";
    case "SETTLED":
      return type === "INCOME" ? "Recebida" : "Paga";
    case "PARTIALLY_PAID":
      return `${scheduleLabels[scheduleStatus]} · faltam ${formatMoney(remainingAmount)}`;
    default:
      return scheduleLabels[scheduleStatus];
  }
}

/** "Alimentação › Mercado": sozinho, o nome da subcategoria pode se repetir. */
export function categoryLabel(categories: Category[], id?: string): string | undefined {
  const category = categories.find((other) => other.id === id);
  const parent = categories.find((other) => other.id === category?.parentId);
  return parent ? `${parent.name} › ${category!.name}` : category?.name;
}
