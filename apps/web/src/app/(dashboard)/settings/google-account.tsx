"use client";

import { useState, type FormEvent } from "react";
import { inputClass, secondaryButtonClass } from "@/components/ui/classes";
import { login } from "@/lib/api/login";

export function GoogleAccount({ email, linked, failed }: { email: string; linked: boolean; failed: boolean }) {
  const [pending, setPending] = useState(false);
  const [error, setError] = useState(
    failed ? `Não foi possível vincular. Use a conta Google de ${email}.` : undefined,
  );

  // Pede a senha sempre: o vínculo exige login recente, e o Google só responderia depois.
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setPending(true);
    setError(undefined);
    const failure = await login(email, String(new FormData(event.currentTarget).get("password")));
    if (failure) {
      setError(failure);
      setPending(false);
    } else {
      // eslint-disable-next-line @next/next/no-location-assign-relative-destination -- o endereço é da API, não do Next.
      window.location.href = "/oauth2/authorization/google";
    }
  }

  return (
    <>
      <p className="mt-1 text-sm text-neutral-600">
        {linked ? "Conta vinculada: você pode entrar com o Google." : "Nenhuma conta vinculada."}
      </p>
      {error && (
        <p role="alert" className="mt-3 text-sm text-red-700">
          {error}
        </p>
      )}
      <form method="post" onSubmit={submit} className="mt-2 flex flex-wrap items-end gap-3">
        <label className="flex flex-col gap-1 text-sm">
          Sua senha
          <input
            name="password"
            type="password"
            autoComplete="current-password"
            required
            maxLength={128}
            className={inputClass}
          />
        </label>
        <button type="submit" disabled={pending} className={secondaryButtonClass}>
          {linked ? "Trocar conta Google" : "Vincular conta Google"}
        </button>
      </form>
    </>
  );
}
