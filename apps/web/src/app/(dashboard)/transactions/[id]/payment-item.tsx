"use client";

import type { FormEvent } from "react";
import { secondaryButtonClass } from "@/components/ui/classes";
import { api } from "@/lib/api/client";
import { formatDate, formatMoney } from "@/lib/format";
import { useSubmission } from "@/lib/use-submission";
import { AdjustmentWarning } from "../adjustment-warning";
import { changedElsewhere, type Account, type Payment, type Transaction } from "../transaction-labels";
import { PaymentFields, readPayment } from "./payment-fields";

export function PaymentItem({
  payment,
  transaction,
  accounts,
  today,
}: {
  payment: Payment;
  transaction: Transaction;
  accounts: Account[];
  today: string;
}) {
  const { pending, submit, message } = useSubmission();
  const income = transaction.type === "INCOME";
  const account = accounts.find((other) => other.id === payment.accountId);
  const params = { path: { id: payment.id } };

  function correct(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const body = { ...readPayment(event.currentTarget), version: transaction.version };
    return submit(() => api.PATCH("/api/v1/payments/{id}", { params, body }), {
      200: income ? "Recebimento corrigido." : "Pagamento corrigido.",
      409: changedElsewhere,
    });
  }

  const reverse = () =>
    submit(() => api.POST("/api/v1/payments/{id}/reverse", { params }), {
      200: income ? "Recebimento estornado." : "Pagamento estornado.",
    });

  return (
    <li className="py-4">
      <p className={`font-display font-semibold tabular-nums wrap-anywhere ${payment.reversed ? "text-muted line-through" : ""}`}>
        {formatMoney(payment.amount)}
      </p>
      <p className="text-sm wrap-anywhere text-muted">
        {formatDate(payment.paymentDate)} · {account?.name}
        {payment.reversed && " · Estornado"}
      </p>
      {!payment.reversed && account?.archived && (
        <p className="mt-1 text-sm text-muted">A conta foi arquivada, e por isso ele não aceita mudanças.</p>
      )}
      {!payment.reversed && !account?.archived && (
        <div className="mt-3 flex flex-col gap-3">
          <details>
            <summary className={`${secondaryButtonClass} cursor-pointer`}>Corrigir…</summary>
            <form onSubmit={correct} className="mt-4 grid gap-4 sm:grid-cols-2">
              {/* A chave troca os campos junto com a versão: texto antigo nunca é salvo por cima de uma mudança. */}
              <PaymentFields
                key={transaction.version}
                income={income}
                correcting
                accounts={accounts}
                accountId={payment.accountId}
                amount={payment.amount.value}
                date={payment.paymentDate}
                today={today}
              />
              <p className="text-sm text-muted sm:col-span-2">
                O saldo passa a contar o valor corrigido desde a data informada. O lançamento antigo continua no
                histórico, com o estorno dele.
              </p>
              <button
                type="submit"
                disabled={pending}
                className={`${secondaryButtonClass} justify-self-start sm:col-span-2`}
              >
                {pending ? "Salvando…" : "Salvar correção"}
              </button>
            </form>
          </details>
          <details>
            <summary className={`${secondaryButtonClass} cursor-pointer`}>Estornar…</summary>
            <p className="mt-4 text-sm wrap-anywhere">
              {income
                ? `${formatMoney(payment.amount)} saem de ${account?.name}`
                : `${formatMoney(payment.amount)} voltam para ${account?.name}`}
              , na data de {formatDate(payment.paymentDate)}, e a transação volta a ter esse valor em aberto.
            </p>
            <AdjustmentWarning account={account} date={payment.paymentDate} />
            <button
              type="button"
              disabled={pending}
              onClick={reverse}
              className={`${secondaryButtonClass} mt-4`}
            >
              {pending ? "Estornando…" : income ? "Estornar recebimento" : "Estornar pagamento"}
            </button>
          </details>
        </div>
      )}
      {message}
    </li>
  );
}
