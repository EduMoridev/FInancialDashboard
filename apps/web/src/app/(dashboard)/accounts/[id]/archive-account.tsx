"use client";

import { secondaryButtonClass } from "@/components/ui/classes";
import { api } from "@/lib/api/client";
import { useSubmission } from "@/lib/use-submission";

export function ArchiveAccount({ id }: { id: string }) {
  const { pending, submit, message } = useSubmission();
  const archive = () => api.POST("/api/v1/accounts/{id}/archive", { params: { path: { id } } });

  return (
    <>
      <details className="mt-4">
        <summary className={`${secondaryButtonClass} cursor-pointer`}>Arquivar…</summary>
        <p className="mt-4 text-sm">
          A conta deixa de aceitar ajustes, edições e lançamentos. O histórico continua guardado.{" "}
          <strong>Não é possível desfazer.</strong>
        </p>
        <button
          type="button"
          disabled={pending}
          onClick={() => submit(archive, { 200: "Conta arquivada." })}
          className={`${secondaryButtonClass} mt-4`}
        >
          {pending ? "Arquivando…" : "Arquivar definitivamente"}
        </button>
      </details>
      {message}
    </>
  );
}
