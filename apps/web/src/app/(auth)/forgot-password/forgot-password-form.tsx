"use client";

import Link from "next/link";
import { useState, type FormEvent } from "react";
import { inputClass, primaryButtonClass } from "@/components/ui/classes";
import { api } from "@/lib/api/client";
import { offline, serverUnavailable, tooManyAttempts } from "@/lib/api/login";

export function ForgotPasswordForm() {
  const [pending, setPending] = useState(false);
  const [sent, setSent] = useState(false);
  const [error, setError] = useState<string>();

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const email = String(new FormData(event.currentTarget).get("email"));
    setPending(true);
    setError(undefined);
    try {
      const { response } = await api.POST("/api/v1/auth/forgot-password", { body: { email } });
      if (response.ok) {
        setSent(true);
      } else {
        setError(response.status === 429 ? tooManyAttempts(response) : serverUnavailable);
      }
    } catch {
      setError(offline);
    }
    setPending(false);
  }

  return (
    <>
      {sent ? (
        <p role="status">
          Se este e-mail for o da conta, você receberá um link válido por 15 minutos. Confira também o spam.
        </p>
      ) : (
        <form method="post" onSubmit={submit} className="flex flex-col gap-4">
          <label className="flex flex-col gap-1 text-sm font-medium">
            E-mail
            <input name="email" type="email" autoComplete="username" required maxLength={255} className={inputClass} />
          </label>
          {error && (
            <p role="alert" className="text-sm text-red-700">
              {error}
            </p>
          )}
          <button type="submit" disabled={pending} className={primaryButtonClass}>
            {pending ? "Enviando…" : "Enviar link"}
          </button>
        </form>
      )}
      <Link href="/login" className="text-center text-sm underline underline-offset-4">
        Voltar ao login
      </Link>
    </>
  );
}
