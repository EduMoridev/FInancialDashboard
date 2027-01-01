"use client";

import { useState, type FormEvent } from "react";
import { secondaryButtonClass } from "@/components/ui/classes";
import { api } from "@/lib/api/client";
import { useSubmission } from "@/lib/use-submission";
import { readTransaction, TransactionFields, type Options } from "../transaction-fields";
import type { Transaction } from "../transaction-labels";

export function EditForm({ transaction, ...options }: Options & { transaction: Transaction }) {
  // A versão acompanha os campos, e não a página: uma atualização da página não pode liberar texto antigo.
  const [version, setVersion] = useState(transaction.version);
  const { pending, submit, message } = useSubmission();

  async function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const body = { ...readTransaction(event.currentTarget), version };
    await submit(
      async () => {
        const result = await api.PATCH("/api/v1/transactions/{id}", {
          params: { path: { id: transaction.id } },
          body,
        });
        if (result.data) {
          setVersion(result.data.version);
        }
        return result;
      },
      { 200: "Transação atualizada." },
    );
  }

  return (
    <>
      <details className="mt-4">
        <summary className={`${secondaryButtonClass} cursor-pointer`}>Editar…</summary>
        <form onSubmit={save} className="mt-4 grid gap-4 sm:grid-cols-2">
          <TransactionFields transaction={transaction} date={transaction.transactionDate} {...options} />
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
