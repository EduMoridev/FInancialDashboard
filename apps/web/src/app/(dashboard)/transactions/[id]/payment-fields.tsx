"use client";

import { useState } from "react";
import { inputClass } from "@/components/ui/classes";
import { AdjustmentWarning } from "../adjustment-warning";
import { largestAmount } from "../transaction-fields";
import type { Account } from "../transaction-labels";

const labelClass = "flex min-w-0 flex-col gap-1 text-sm";

/** Conta, valor e data de um pagamento novo. Em uma correção, `accountId` e `date` são os do pagamento antigo. */
export function PaymentFields({
  income,
  correcting = false,
  accounts,
  accountId,
  amount,
  date,
  today,
}: {
  income: boolean;
  correcting?: boolean;
  accounts: Account[];
  accountId?: string;
  amount: string;
  date: string;
  today: string;
}) {
  const active = accounts.filter((account) => !account.archived);
  const [chosen, setChosen] = useState(active.some((account) => account.id === accountId) ? accountId! : "");
  const [paidOn, setPaidOn] = useState(date);
  const account = active.find((other) => other.id === chosen);
  // O estorno de uma correção mexe na conta e na data antigas, mesmo que as novas sejam outras.
  const previous = correcting ? active.find((other) => other.id === accountId) : undefined;

  return (
    <>
      <label className={labelClass}>
        Conta
        <select
          name="accountId"
          required
          value={chosen}
          onChange={(event) => setChosen(event.target.value)}
          className={inputClass}
        >
          <option value="">Escolha a conta</option>
          {active.map(({ id, name }) => (
            <option key={id} value={id}>
              {name}
            </option>
          ))}
        </select>
      </label>
      <label className={labelClass}>
        {income ? "Valor recebido (R$)" : "Valor pago (R$)"}
        <input
          name="amount"
          type="number"
          step="0.01"
          min="0.01"
          max={largestAmount}
          required
          defaultValue={amount}
          className={inputClass}
        />
      </label>
      <label className={labelClass}>
        {income ? "Recebido em" : "Pago em"}
        <input
          name="paymentDate"
          type="date"
          required
          min={account?.openingDate}
          max={today}
          value={paidOn}
          onChange={(event) => setPaidOn(event.target.value)}
          className={inputClass}
        />
      </label>
      {previous !== account && <AdjustmentWarning account={previous} date={date} />}
      <AdjustmentWarning account={account} date={previous === account && date < paidOn ? date : paidOn} />
    </>
  );
}

export function readPayment(form: HTMLFormElement) {
  const fields = new FormData(form);
  return {
    accountId: String(fields.get("accountId")),
    amount: { value: String(fields.get("amount")), currency: "BRL" },
    paymentDate: String(fields.get("paymentDate")),
  };
}
