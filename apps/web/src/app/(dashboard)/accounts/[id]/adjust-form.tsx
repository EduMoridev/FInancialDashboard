"use client";

import { useState, type FormEvent } from "react";
import { inputClass, primaryButtonClass } from "@/components/ui/classes";
import { api } from "@/lib/api/client";
import { useSubmission } from "@/lib/use-submission";

export function AdjustForm({ id }: { id: string }) {
  // A mesma chave em toda nova tentativa: se a resposta se perder, repetir não ajusta de novo.
  const [key, setKey] = useState(() => crypto.randomUUID());
  const { pending, submit, message } = useSubmission();

  async function adjust(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const fields = new FormData(form);
    const status = await submit(
      () =>
        api.POST("/api/v1/accounts/{id}/adjustments", {
          params: { path: { id }, header: { "Idempotency-Key": key } },
          body: { balance: String(fields.get("balance")), reason: String(fields.get("reason")) },
        }),
      {
        200: "Saldo ajustado.",
        409: "O ajuste anterior já tinha sido salvo. Confira o saldo antes de ajustar de novo.",
      },
    );
    if (status === 200) {
      form.reset();
    }
    if (status === 200 || status === 409) {
      setKey(crypto.randomUUID());
    }
  }

  return (
    <>
      <p id="adjust-hint" className="mt-1 text-sm text-muted">
        Informe o saldo que o banco mostra agora. A diferença é lançada com a data de hoje e não conta como receita nem
        despesa.
      </p>
      <form onSubmit={adjust} className="mt-4 grid gap-4 sm:grid-cols-2">
        <label className="flex flex-col gap-1 text-sm">
          Saldo real (R$)
          <input
            name="balance"
            type="number"
            step="0.01"
            required
            aria-describedby="adjust-hint"
            className={inputClass}
          />
        </label>
        <label className="flex flex-col gap-1 text-sm">
          Motivo
          <input name="reason" required maxLength={200} autoComplete="off" className={inputClass} />
        </label>
        <button type="submit" disabled={pending} className={`${primaryButtonClass} justify-self-start sm:col-span-2`}>
          {pending ? "Ajustando…" : "Ajustar saldo"}
        </button>
      </form>
      {message}
    </>
  );
}
