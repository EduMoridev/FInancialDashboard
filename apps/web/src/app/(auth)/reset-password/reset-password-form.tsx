"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState, type FormEvent } from "react";
import { inputClass, primaryButtonClass } from "@/components/ui/classes";
import { api } from "@/lib/api/client";
import { offline, serverUnavailable } from "@/lib/api/login";

export function ResetPasswordForm() {
  const router = useRouter();
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string>();
  const [invalidLink, setInvalidLink] = useState(false);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const password = String(new FormData(event.currentTarget).get("password"));
    setPending(true);
    setError(undefined);
    try {
      // O token vem no fragmento do link, que o navegador não envia ao servidor.
      const token = location.hash.slice(1);
      const { response } = await api.POST("/api/v1/auth/reset-password", { body: { token, password } });
      if (response.ok) {
        router.replace("/login?password=changed");
        return;
      }
      // O formulário já garante o tamanho da senha: 400 só pode ser o link.
      if (response.status === 400) {
        setInvalidLink(true);
      } else {
        setError(serverUnavailable);
      }
    } catch {
      setError(offline);
    }
    setPending(false);
  }

  if (invalidLink) {
    return (
      <>
        <p role="alert">Este link não vale mais: ele expirou, já foi usado ou foi substituído por um mais novo.</p>
        <Link href="/forgot-password" className="text-sm underline underline-offset-4">
          Pedir outro link
        </Link>
      </>
    );
  }

  return (
    <form method="post" onSubmit={submit} className="flex flex-col gap-4">
      <label className="flex flex-col gap-1 text-sm font-medium">
        Nova senha (mínimo de 12 caracteres)
        <input
          name="password"
          type="password"
          autoComplete="new-password"
          required
          minLength={12}
          maxLength={128}
          className={inputClass}
        />
      </label>
      <p className="text-sm text-neutral-600">Todas as sessões abertas serão encerradas.</p>
      {error && (
        <p role="alert" className="text-sm text-red-700">
          {error}
        </p>
      )}
      <button type="submit" disabled={pending} className={primaryButtonClass}>
        {pending ? "Salvando…" : "Salvar senha"}
      </button>
    </form>
  );
}
