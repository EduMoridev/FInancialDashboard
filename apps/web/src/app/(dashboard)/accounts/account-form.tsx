"use client";

import { useRouter } from "next/navigation";
import { useState, type FormEvent } from "react";
import { inputClass, primaryButtonClass, secondaryButtonClass } from "@/components/ui/classes";
import { api } from "@/lib/api/client";
import { offline, serverUnavailable } from "@/lib/api/login";
import { accountTypes, type AccountType } from "./account-types";

const labelClass = "flex flex-col gap-1 text-sm";
const fieldClass = `${inputClass} min-h-11`;

export function AccountForm({ today }: { today: string }) {
  const router = useRouter();
  // A mesma chave em toda nova tentativa: se a resposta se perder, repetir não abre outra conta.
  const [key, setKey] = useState(() => crypto.randomUUID());
  const [pending, setPending] = useState(false);
  const [result, setResult] = useState<{ error: boolean; text: string }>();

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const fields = new FormData(form);
    const text = (name: string) => String(fields.get(name));
    setPending(true);
    setResult(undefined);
    try {
      const { response, error } = await api.POST("/api/v1/accounts", {
        params: { header: { "Idempotency-Key": key } },
        body: {
          name: text("name"),
          type: text("type") as AccountType,
          currency: "BRL",
          openingBalance: text("openingBalance"),
          openingDate: text("openingDate"),
        },
      });
      setResult({ error: !response.ok, text: describe(response.status, error) });
      if (response.ok) {
        form.reset();
      }
      if (response.ok || response.status === 409) {
        setKey(crypto.randomUUID());
      }
      if (response.ok || response.status === 409 || response.status === 401) {
        // Atualiza a lista ou leva ao login se a sessão terminou.
        router.refresh();
      }
    } catch {
      setResult({ error: true, text: offline });
    }
    setPending(false);
  }

  return (
    <div className="mt-4">
      <details>
        <summary className={`${secondaryButtonClass} inline-flex min-h-11 cursor-pointer items-center`}>
          Nova conta
        </summary>
        <form onSubmit={submit} className="mt-4 grid gap-4 sm:grid-cols-2">
          <label className={labelClass}>
            Nome
            <input name="name" required maxLength={100} autoComplete="off" className={fieldClass} />
          </label>
          <label className={labelClass}>
            Tipo
            <select name="type" className={fieldClass}>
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
              className={fieldClass}
            />
            <span id="opening-balance-hint" className="text-neutral-600">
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
              className={fieldClass}
            />
          </label>
          <button
            type="submit"
            disabled={pending}
            className={`${primaryButtonClass} min-h-11 justify-self-start sm:col-span-2`}
          >
            {pending ? "Criando…" : "Criar conta"}
          </button>
        </form>
      </details>
      {result && (
        <p role={result.error ? "alert" : "status"} className={`mt-3 text-sm ${result.error ? "text-red-700" : ""}`}>
          {result.text}
        </p>
      )}
    </div>
  );
}

function describe(status: number, problem: unknown) {
  switch (status) {
    case 201:
      return "Conta criada.";
    case 400:
      return "Confira os campos: há um valor inválido.";
    case 401:
      return "Sua sessão terminou. Entre novamente.";
    case 409:
      return "O envio anterior já tinha sido salvo. Confira a lista antes de criar outra conta.";
    case 422:
      return (problem as { detail: string }).detail;
    default:
      return serverUnavailable;
  }
}
