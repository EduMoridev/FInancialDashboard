"use client";

import { useState, type FormEvent } from "react";
import { inputClass, primaryButtonClass } from "@/components/ui/classes";
import { api } from "@/lib/api/client";
import { useSubmission } from "@/lib/use-submission";
import { accountTypes, type AccountType } from "./account-types";

const labelClass = "flex flex-col gap-1 text-sm";

export function AccountForm({ today }: { today: string }) {
  // A mesma chave em toda nova tentativa: se a resposta se perder, repetir não abre outra conta.
  const [key, setKey] = useState(() => crypto.randomUUID());
  const { pending, submit, message } = useSubmission();

  async function create(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const fields = new FormData(form);
    const text = (name: string) => String(fields.get(name));
    const status = await submit(
      () =>
        api.POST("/api/v1/accounts", {
          params: { header: { "Idempotency-Key": key } },
          body: {
            name: text("name"),
            type: text("type") as AccountType,
            currency: "BRL",
            openingBalance: text("openingBalance"),
            openingDate: text("openingDate"),
          },
        }),
      {
        201: "Conta criada.",
        409: "O envio anterior já tinha sido salvo. Confira a lista antes de criar outra conta.",
      },
    );
    if (status === 201) {
      form.reset();
    }
    if (status === 201 || status === 409) {
      setKey(crypto.randomUUID());
    }
  }

  return (
    <div className="mt-4">
      <details className="group">
        <summary className={`${primaryButtonClass} cursor-pointer group-open:bg-surface-2 group-open:text-foreground`}>
          Nova conta
        </summary>
        <form onSubmit={create} className="mt-4 grid gap-4 sm:grid-cols-2">
          <label className={labelClass}>
            Nome
            <input name="name" required maxLength={100} autoComplete="off" className={inputClass} />
          </label>
          <label className={labelClass}>
            Tipo
            <select name="type" className={inputClass}>
              {Object.entries(accountTypes).map(([type, label]) => (
                <option key={type} value={type}>
                  {label}
                </option>
              ))}
            </select>
          </label>
          <label className={labelClass}>
            Saldo inicial (R$)
            <input
              name="openingBalance"
              type="number"
              step="0.01"
              required
              aria-describedby="opening-balance-hint"
              className={inputClass}
            />
            <span id="opening-balance-hint" className="text-muted">
              Use o sinal de menos se a conta estiver devendo.
            </span>
          </label>
          <label className={labelClass}>
            Data desse saldo
            <input
              name="openingDate"
              type="date"
              required
              min="1900-01-01"
              max={today}
              defaultValue={today}
              className={inputClass}
            />
          </label>
          <button
            type="submit"
            disabled={pending}
            className={`${primaryButtonClass} justify-self-start sm:col-span-2`}
          >
            {pending ? "Criando…" : "Criar conta"}
          </button>
        </form>
      </details>
      {message}
    </div>
  );
}
