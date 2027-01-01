"use client";

import { secondaryButtonClass } from "@/components/ui/classes";
import { api } from "@/lib/api/client";
import { useSubmission } from "@/lib/use-submission";

export function CancelTransaction({ id }: { id: string }) {
  const { pending, submit, message } = useSubmission();
  const cancel = () => api.POST("/api/v1/transactions/{id}/cancel", { params: { path: { id } } });

  return (
    <>
      <details className="mt-4">
        <summary className={`${secondaryButtonClass} cursor-pointer`}>Cancelar…</summary>
        <p className="mt-4 text-sm">
          Ela continua na lista como cancelada e não aceita mais mudanças. <strong>Não é possível desfazer.</strong>
        </p>
        <button
          type="button"
          disabled={pending}
          onClick={() => submit(cancel, { 200: "Transação cancelada." })}
          className={`${secondaryButtonClass} mt-4`}
        >
          {pending ? "Cancelando…" : "Cancelar definitivamente"}
        </button>
      </details>
      {message}
    </>
  );
}
