"use client";

import { useRouter } from "next/navigation";
import { useState, type FormEvent } from "react";
import { api } from "@/lib/api/client";

const inputClass =
  "rounded-md border border-neutral-500 bg-white px-3 py-2 text-base focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-neutral-900";

export function LoginForm() {
  const router = useRouter();
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string>();

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    setPending(true);
    setError(undefined);
    try {
      const { response } = await api.POST("/api/v1/auth/login", {
        body: { email: String(form.get("email")), password: String(form.get("password")) },
      });
      if (response.ok) {
        router.replace("/");
        return;
      }
      setError(errorMessage(response));
    } catch {
      setError("Sem conexão. Verifique a internet e tente novamente.");
    }
    setPending(false);
  }

  // method="post": se o JavaScript ainda não carregou, a senha não vai parar na URL.
  return (
    <form method="post" onSubmit={submit} className="flex flex-col gap-4">
      <label className="flex flex-col gap-1 text-sm font-medium">
        E-mail
        <input name="email" type="email" autoComplete="username" required maxLength={255} className={inputClass} />
      </label>
      <label className="flex flex-col gap-1 text-sm font-medium">
        Senha
        <input
          name="password"
          type="password"
          autoComplete="current-password"
          required
          maxLength={128}
          className={inputClass}
        />
      </label>
      {error && (
        <p role="alert" className="text-sm text-red-700">
          {error}
        </p>
      )}
      <button
        type="submit"
        disabled={pending}
        className="rounded-md bg-neutral-900 px-4 py-2 font-medium text-white focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-neutral-900 disabled:opacity-60"
      >
        {pending ? "Entrando…" : "Entrar"}
      </button>
    </form>
  );
}

function errorMessage(response: Response) {
  if (response.status === 401) {
    return "E-mail ou senha inválidos.";
  }
  if (response.status === 429) {
    const minutes = Math.ceil(Number(response.headers.get("Retry-After")) / 60);
    return `Muitas tentativas. Tente novamente em ${minutes} min.`;
  }
  return "Servidor indisponível. Ele pode estar iniciando; tente novamente em instantes.";
}
