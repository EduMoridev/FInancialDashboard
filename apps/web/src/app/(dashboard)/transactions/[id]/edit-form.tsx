"use client";

import type { FormEvent } from "react";
import { secondaryButtonClass } from "@/components/ui/classes";
import { api } from "@/lib/api/client";
import { formatDate } from "@/lib/format";
import { useSubmission } from "@/lib/use-submission";
import { AdjustmentWarning } from "../adjustment-warning";
import { readTransaction, TransactionFields, type Options } from "../transaction-fields";
import { changedElsewhere, type Payment, type Transaction } from "../transaction-labels";

/** @param paidAtOnce o pagamento único que quitou a transação e acompanha o valor dela */
export function EditForm({
  transaction,
  paidAtOnce,
  ...options
}: Options & { transaction: Transaction; paidAtOnce?: Payment }) {
  const { pending, submit, message } = useSubmission();

  async function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const body = { ...readTransaction(event.currentTarget), version: transaction.version };
    await submit(
      () => api.PATCH("/api/v1/transactions/{id}", { params: { path: { id: transaction.id } }, body }),
      { 200: "Transação atualizada.", 409: changedElsewhere },
    );
  }

  return (
    <>
      <details className="mt-4">
        <summary className={`${secondaryButtonClass} cursor-pointer`}>Editar…</summary>
        <form onSubmit={save} className="mt-4 grid gap-4 sm:grid-cols-2">
          {/* A chave troca os campos junto com a versão: texto antigo nunca é salvo por cima de uma mudança. */}
          <TransactionFields
            key={transaction.version}
            transaction={transaction}
            date={transaction.transactionDate}
            {...options}
          />
          {paidAtOnce && (
            <div className="text-sm sm:col-span-2">
              <p className="text-muted">
                Se o valor mudar, o {transaction.type === "INCOME" ? "recebimento" : "pagamento"} de{" "}
                {formatDate(paidAtOnce.paymentDate)} é corrigido junto, na mesma data.
              </p>
              <AdjustmentWarning
                account={options.accounts.find((account) => account.id === paidAtOnce.accountId)}
                date={paidAtOnce.paymentDate}
              />
            </div>
          )}
          <button
            type="submit"
            disabled={pending}
            className={`${secondaryButtonClass} justify-self-start sm:col-span-2`}
          >
            {pending ? "Salvando…" : "Salvar"}
          </button>
        </form>
      </details>
      {message}
    </>
  );
}
