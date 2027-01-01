"use client";

import { useState, type FormEvent } from "react";
import { primaryButtonClass } from "@/components/ui/classes";
import { api } from "@/lib/api/client";
import { useSubmission } from "@/lib/use-submission";
import type { Account, Transaction } from "../transaction-labels";
import { PaymentFields, readPayment } from "./payment-fields";

export function PayForm({
  transaction,
  accounts,
  today,
}: {
  transaction: Transaction;
  accounts: Account[];
  today: string;
}) {
  // A mesma chave em toda nova tentativa: se a resposta se perder, repetir não paga duas vezes.
  const [key, setKey] = useState(() => crypto.randomUUID());
  const { pending, submit, message } = useSubmission();
  const income = transaction.type === "INCOME";

  async function pay(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const body = readPayment(event.currentTarget);
    const status = await submit(
      () =>
        api.POST("/api/v1/transactions/{id}/payments", {
          params: { path: { id: transaction.id }, header: { "Idempotency-Key": key } },
          body,
        }),
      {
        200: income ? "Recebimento registrado." : "Pagamento registrado.",
        409: "O envio anterior já tinha sido salvo. Confira a lista antes de registrar outro.",
      },
    );
    if (status === 200 || status === 409) {
      setKey(crypto.randomUUID());
    }
  }

  return (
    <div className="mt-4">
      {transaction.paymentStatus === "SETTLED" ? (
        <p className="text-sm text-muted">{income ? "Nada falta receber." : "Nada falta pagar."}</p>
      ) : accounts.every((account) => account.archived) ? (
        <p className="text-sm text-muted">Cadastre uma conta para registrar {income ? "o recebimento" : "o pagamento"}.</p>
      ) : (
        <details className="group">
          <summary className={`${primaryButtonClass} cursor-pointer group-open:bg-surface-2 group-open:text-foreground`}>
            {income ? "Receber" : "Pagar"}
          </summary>
          <form onSubmit={pay} className="mt-4 grid gap-4 sm:grid-cols-2">
            {/* A chave recomeça os campos com o que ainda falta. */}
            <PaymentFields
              key={transaction.version}
              income={income}
              accounts={accounts}
              accountId={transaction.defaultAccountId}
              amount={transaction.remainingAmount.value}
              date={today}
              today={today}
            />
            <button
              type="submit"
              disabled={pending}
              className={`${primaryButtonClass} justify-self-start sm:col-span-2`}
            >
              {pending ? "Registrando…" : income ? "Registrar recebimento" : "Registrar pagamento"}
            </button>
          </form>
        </details>
      )}
      {message}
    </div>
  );
}
