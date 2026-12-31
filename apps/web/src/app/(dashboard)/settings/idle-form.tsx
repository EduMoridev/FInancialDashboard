"use client";

import { useRouter } from "next/navigation";
import { useState, type FormEvent } from "react";
import { inputClass, secondaryButtonClass } from "@/components/ui/classes";
import { api } from "@/lib/api/client";
import { offline, serverUnavailable } from "@/lib/api/login";

export function IdleForm({ minutes }: { minutes: number }) {
  const router = useRouter();
  const [pending, setPending] = useState(false);
  const [result, setResult] = useState<{ error: boolean; text: string }>();

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const idleMinutes = Number(new FormData(event.currentTarget).get("idleMinutes"));
    setPending(true);
    setResult(undefined);
    try {
      const { response } = await api.PATCH("/api/v1/settings", { body: { idleMinutes } });
      setResult(response.ok ? { error: false, text: "Salvo." } : { error: true, text: serverUnavailable });
      // Atualiza o bloqueio desta tela ou leva ao login se a sessão terminou.
      router.refresh();
    } catch {
      setResult({ error: true, text: offline });
    }
    setPending(false);
  }

  return (
    <form onSubmit={submit} className="mt-2 flex flex-wrap items-end gap-3">
      <label className="flex flex-col gap-1 text-sm">
        Minutos sem uso (5 a 240)
        <input
          name="idleMinutes"
          type="number"
          inputMode="numeric"
          min={5}
          max={240}
          required
          defaultValue={minutes}
          className={`${inputClass} w-28`}
        />
      </label>
      <button type="submit" disabled={pending} className={secondaryButtonClass}>
        Salvar
      </button>
      {result && (
        <p role={result.error ? "alert" : "status"} className={`text-sm ${result.error ? "text-red-700" : ""}`}>
          {result.text}
        </p>
      )}
    </form>
  );
}
