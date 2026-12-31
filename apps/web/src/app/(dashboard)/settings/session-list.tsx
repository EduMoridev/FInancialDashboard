"use client";

import { useRouter } from "next/navigation";
import { useState, type FormEvent } from "react";
import { inputClass, primaryButtonClass, secondaryButtonClass } from "@/components/ui/classes";
import { api } from "@/lib/api/client";
import { login, offline, serverUnavailable } from "@/lib/api/login";
import type { components } from "@/lib/api/schema";
import { describeDevice } from "./describe-device";

type OpenSession = components["schemas"]["OpenSession"];

const dateTime = new Intl.DateTimeFormat("pt-BR", {
  dateStyle: "short",
  timeStyle: "short",
  timeZone: "America/Sao_Paulo",
});

export function SessionList({ email, sessions }: { email: string; sessions: OpenSession[] }) {
  const router = useRouter();
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string>();
  const [confirming, setConfirming] = useState<string>();

  async function revoke(id: string) {
    setPending(true);
    setError(undefined);
    try {
      const { response, error: problem } = await api.DELETE("/api/v1/auth/sessions/{id}", { params: { path: { id } } });
      if ((problem as { code?: string } | undefined)?.code === "REAUTHENTICATION_REQUIRED") {
        setConfirming(id);
      } else if (response.ok || response.status === 404 || response.status === 401) {
        setConfirming(undefined);
        // 404: já tinha terminado. 401: esta sessão terminou e a atualização leva ao login.
        router.refresh();
      } else {
        setError(serverUnavailable);
      }
    } catch {
      setError(offline);
    }
    setPending(false);
  }

  async function confirmPassword(event: FormEvent<HTMLFormElement>, id: string) {
    event.preventDefault();
    setPending(true);
    const failure = await login(email, String(new FormData(event.currentTarget).get("password")));
    if (failure) {
      setError(failure);
      setPending(false);
    } else {
      await revoke(id);
    }
  }

  return (
    <>
      {error && (
        <p role="alert" className="mt-3 text-sm text-red-700">
          {error}
        </p>
      )}
      <ul className="mt-3 divide-y divide-neutral-200 border-y border-neutral-200">
        {sessions.map((session) => (
          <li key={session.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
            <div className="text-sm">
              <p className="font-medium">
                {describeDevice(session.userAgent)}
                {session.current && " (esta sessão)"}
              </p>
              <p className="text-neutral-600">
                Login em {dateTime.format(new Date(session.createdAt))} · último uso em{" "}
                {dateTime.format(new Date(session.lastAccessedAt))}
              </p>
            </div>
            {!session.current && confirming !== session.id && (
              <button type="button" disabled={pending} onClick={() => revoke(session.id)} className={secondaryButtonClass}>
                Encerrar
              </button>
            )}
            {confirming === session.id && (
              <form
                method="post"
                onSubmit={(event) => confirmPassword(event, session.id)}
                className="flex w-full flex-wrap items-end gap-3"
              >
                <label className="flex flex-col gap-1 text-sm">
                  Confirme sua senha para encerrar
                  <input
                    name="password"
                    type="password"
                    autoComplete="current-password"
                    required
                    autoFocus
                    maxLength={128}
                    className={inputClass}
                  />
                </label>
                <button type="submit" disabled={pending} className={primaryButtonClass}>
                  Confirmar
                </button>
                <button type="button" onClick={() => setConfirming(undefined)} className={secondaryButtonClass}>
                  Cancelar
                </button>
              </form>
            )}
          </li>
        ))}
      </ul>
    </>
  );
}
