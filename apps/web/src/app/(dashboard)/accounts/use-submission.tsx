"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { offline, serverUnavailable } from "@/lib/api/login";

/** Envio de um formulário de conta. Devolve o status HTTP, ou nada se não houve resposta. */
export function useSubmission() {
  const router = useRouter();
  const [pending, setPending] = useState(false);
  const [result, setResult] = useState<{ error: boolean; text: string }>();

  async function submit(send: () => Promise<{ response: Response; error?: unknown }>, texts: Record<number, string>) {
    setPending(true);
    setResult(undefined);
    try {
      const { response, error } = await send();
      setResult({ error: !response.ok, text: texts[response.status] ?? describe(response.status, error) });
      if (response.ok || response.status === 409 || response.status === 401) {
        // Mostra o que mudou ou leva ao login se a sessão terminou.
        router.refresh();
      }
      return response.status;
    } catch {
      setResult({ error: true, text: offline });
    } finally {
      setPending(false);
    }
  }

  const message = result && (
    <p role={result.error ? "alert" : "status"} className={`mt-3 text-sm ${result.error ? "text-danger" : ""}`}>
      {result.text}
    </p>
  );
  return { pending, submit, message };
}

function describe(status: number, problem: unknown) {
  switch (status) {
    case 400:
      return "Confira os campos: há um valor inválido.";
    case 401:
      return "Sua sessão terminou. Entre novamente.";
    case 404:
    case 409:
    case 422:
      return (problem as { detail: string }).detail;
    default:
      return serverUnavailable;
  }
}
