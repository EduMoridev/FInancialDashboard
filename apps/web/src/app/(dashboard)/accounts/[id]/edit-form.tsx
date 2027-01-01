"use client";

import { useState, type FormEvent } from "react";
import { inputClass, secondaryButtonClass } from "@/components/ui/classes";
import { api } from "@/lib/api/client";
import type { components } from "@/lib/api/schema";
import { useSubmission } from "@/lib/use-submission";
import { accountTypes, type AccountType } from "../account-types";

export function EditForm({ account }: { account: components["schemas"]["AccountResponse"] }) {
  // A versão acompanha os campos, e não a página: uma atualização da página não pode liberar texto antigo.
  const [version, setVersion] = useState(account.version);
  const { pending, submit, message } = useSubmission();

  async function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    await submit(
      async () => {
        const result = await api.PATCH("/api/v1/accounts/{id}", {
          params: { path: { id: account.id } },
          body: { name: String(fields.get("name")), type: fields.get("type") as AccountType, version },
        });
        if (result.data) {
          setVersion(result.data.version);
        }
        return result;
      },
      { 200: "Conta atualizada." },
    );
  }

  return (
    <>
      <form onSubmit={save} className="mt-4 grid gap-4 sm:grid-cols-2">
        <label className="flex flex-col gap-1 text-sm">
          Nome
          <input
            name="name"
            required
            maxLength={100}
            autoComplete="off"
            defaultValue={account.name}
            className={inputClass}
          />
        </label>
        <label className="flex flex-col gap-1 text-sm">
          Tipo
          <select name="type" defaultValue={account.type} className={inputClass}>
            {Object.entries(accountTypes).map(([type, label]) => (
              <option key={type} value={type}>
                {label}
              </option>
            ))}
          </select>
        </label>
        <button type="submit" disabled={pending} className={`${secondaryButtonClass} justify-self-start sm:col-span-2`}>
          {pending ? "Salvando…" : "Salvar"}
        </button>
      </form>
      {message}
    </>
  );
}
