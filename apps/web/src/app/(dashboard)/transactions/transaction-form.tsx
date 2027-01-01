"use client";

import { useState, type FormEvent } from "react";
import { primaryButtonClass } from "@/components/ui/classes";
import { api } from "@/lib/api/client";
import { useSubmission } from "@/lib/use-submission";
import { readTransaction, TransactionFields, type Options } from "./transaction-fields";

export function TransactionForm({ today, ...options }: Options & { today: string }) {
  // A mesma chave em toda nova tentativa: se a resposta se perder, repetir não cria outra transação.
  const [key, setKey] = useState(() => crypto.randomUUID());
  const [created, setCreated] = useState(0);
  const { pending, submit, message } = useSubmission();

  async function create(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const body = readTransaction(event.currentTarget);
    const status = await submit(
      () => api.POST("/api/v1/transactions", { params: { header: { "Idempotency-Key": key } }, body }),
      {
        201: "Transação criada.",
        409: "O envio anterior já tinha sido salvo. Confira a lista antes de criar outra transação.",
      },
    );
    if (status === 201) {
      setCreated(created + 1);
    }
    if (status === 201 || status === 409) {
      setKey(crypto.randomUUID());
    }
  }

  return (
    <div className="mt-4">
      <details className="group">
        <summary className={`${primaryButtonClass} cursor-pointer group-open:bg-surface-2 group-open:text-foreground`}>
          Nova transação
        </summary>
        <form onSubmit={create} className="mt-4 grid gap-4 sm:grid-cols-2">
          {/* A chave devolve todos os campos ao começo depois de criar, inclusive o tipo. */}
          <TransactionFields key={created} date={today} {...options} />
          <button
            type="submit"
            disabled={pending}
            className={`${primaryButtonClass} justify-self-start sm:col-span-2`}
          >
            {pending ? "Criando…" : "Criar transação"}
          </button>
        </form>
      </details>
      {message}
    </div>
  );
}
