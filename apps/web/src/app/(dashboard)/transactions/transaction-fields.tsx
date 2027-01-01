"use client";

import { useState } from "react";
import { inputClass } from "@/components/ui/classes";
import type { components } from "@/lib/api/schema";
import { AdjustmentWarning } from "./adjustment-warning";
import { categoryTypes, type Category, type CategoryType } from "../categories/category-types";
import { categoryLabel, paymentMethods, type Account, type PaymentMethod, type Transaction } from "./transaction-labels";

export type Options = { categories: Category[]; accounts: Account[] };

/** O maior valor que a API aceita. */
export const largestAmount = "999999999999.99";

const labelClass = "flex min-w-0 flex-col gap-1 text-sm";

/** Campos do cadastro e da edição. No cadastro, `date` é hoje, e dá para registrar o que já foi pago. */
export function TransactionFields({
  transaction,
  date,
  categories,
  accounts,
}: Options & { transaction?: Transaction; date: string }) {
  const [type, setType] = useState<CategoryType>(transaction?.type ?? "EXPENSE");
  const [accountId, setAccountId] = useState(transaction?.defaultAccountId ?? "");
  const [paidOn, setPaidOn] = useState<string>();
  const income = type === "INCOME";
  // O que foi arquivado depois continua na lista da transação que já o usa, senão salvar apagaria a escolha.
  const selectable = categories
    .filter((category) => category.type === type && (!category.archived || category.id === transaction?.categoryId))
    .map((category) => ({
      id: category.id,
      label: `${categoryLabel(categories, category.id)}${category.archived ? " (arquivada)" : ""}`,
    }))
    .sort((a, b) => a.label.localeCompare(b.label, "pt-BR"));
  const usable = accounts.filter((account) => !account.archived || account.id === transaction?.defaultAccountId);
  const account = accounts.find((other) => other.id === accountId);

  return (
    <>
      <label className={labelClass}>
        Tipo
        <select
          name="type"
          value={type}
          onChange={(event) => setType(event.target.value as CategoryType)}
          className={inputClass}
        >
          {Object.entries(categoryTypes).map(([value, label]) => (
            <option key={value} value={value}>
              {label}
            </option>
          ))}
        </select>
      </label>
      <label className={labelClass}>
        Valor (R$)
        <input
          name="amount"
          type="number"
          step="0.01"
          min="0.01"
          max={largestAmount}
          required
          defaultValue={transaction?.amount.value}
          className={inputClass}
        />
      </label>
      <label className={`${labelClass} sm:col-span-2`}>
        Título
        <input
          name="title"
          required
          maxLength={150}
          autoComplete="off"
          defaultValue={transaction?.title}
          className={inputClass}
        />
      </label>
      <label className={labelClass}>
        Data
        <input
          name="transactionDate"
          type="date"
          required
          min="1900-01-01"
          max="2100-12-31"
          defaultValue={transaction?.transactionDate ?? date}
          className={inputClass}
        />
      </label>
      <label className={labelClass}>
        Vencimento (opcional)
        <input
          name="dueDate"
          type="date"
          min="1900-01-01"
          max="2100-12-31"
          defaultValue={transaction?.dueDate}
          className={inputClass}
        />
      </label>
      <label className={labelClass}>
        Categoria
        {/* A chave limpa a escolha quando o tipo muda. */}
        <select
          key={type}
          name="categoryId"
          defaultValue={type === transaction?.type ? transaction.categoryId : ""}
          className={inputClass}
        >
          <option value="">Sem categoria</option>
          {selectable.map(({ id, label }) => (
            <option key={id} value={id}>
              {label}
            </option>
          ))}
        </select>
      </label>
      <label className={labelClass}>
        {paidOn === undefined ? "Conta sugerida" : income ? "Conta que recebeu" : "Conta que pagou"}
        <select
          name="defaultAccountId"
          value={accountId}
          onChange={(event) => setAccountId(event.target.value)}
          required={paidOn !== undefined}
          className={inputClass}
        >
          <option value="">{paidOn === undefined ? "Decidir depois" : "Escolha a conta"}</option>
          {usable.map((account) => (
            <option key={account.id} value={account.id}>
              {account.name}
              {account.archived ? " (arquivada)" : ""}
            </option>
          ))}
        </select>
      </label>
      <label className={labelClass}>
        {income ? "De quem (opcional)" : "Para quem (opcional)"}
        <input
          name="counterparty"
          maxLength={150}
          autoComplete="off"
          defaultValue={transaction?.counterparty}
          className={inputClass}
        />
      </label>
      <label className={labelClass}>
        Forma de pagamento
        <select name="paymentMethod" defaultValue={transaction?.paymentMethod} className={inputClass}>
          <option value="">Não informada</option>
          {Object.entries(paymentMethods).map(([value, label]) => (
            <option key={value} value={value}>
              {label}
            </option>
          ))}
        </select>
      </label>
      <label className={`${labelClass} sm:col-span-2`}>
        Descrição (opcional)
        <textarea
          name="description"
          rows={2}
          maxLength={2000}
          defaultValue={transaction?.description}
          className={inputClass}
        />
      </label>
      {!transaction && usable.length > 0 && (
        <label className="flex min-h-11 items-center gap-3 text-sm">
          <input
            type="checkbox"
            checked={paidOn !== undefined}
            onChange={(event) => {
              const chosen = String(new FormData(event.target.form!).get("transactionDate"));
              setPaidOn(event.target.checked ? (chosen && chosen < date ? chosen : date) : undefined);
            }}
            className="size-5 accent-accent"
          />
          {income ? "Já foi recebida" : "Já foi paga"}
        </label>
      )}
      {paidOn !== undefined && (
        <>
          <label className={labelClass}>
            {income ? "Recebida em" : "Paga em"}
            <input
              name="paymentDate"
              type="date"
              required
              min={account?.openingDate}
              max={date}
              value={paidOn}
              onChange={(event) => setPaidOn(event.target.value)}
              className={inputClass}
            />
          </label>
          <AdjustmentWarning account={account} date={paidOn} />
        </>
      )}
    </>
  );
}

/** O que a API recebe. Campo vazio não é enviado, e a API o grava sem valor. */
export function readTransaction(form: HTMLFormElement): components["schemas"]["TransactionRequest"] {
  const fields = new FormData(form);
  const text = (name: string) => String(fields.get(name));
  const optional = (name: string) => text(name) || undefined;
  return {
    type: text("type") as CategoryType,
    title: text("title"),
    amount: { value: text("amount"), currency: "BRL" },
    transactionDate: text("transactionDate"),
    dueDate: optional("dueDate"),
    categoryId: optional("categoryId"),
    defaultAccountId: optional("defaultAccountId"),
    counterparty: optional("counterparty"),
    paymentMethod: optional("paymentMethod") as PaymentMethod | undefined,
    description: optional("description"),
    payment: fields.get("paymentDate")
      ? { accountId: text("defaultAccountId"), paymentDate: text("paymentDate") }
      : undefined,
  };
}
