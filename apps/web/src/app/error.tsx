"use client";

import { secondaryButtonClass } from "@/components/ui/classes";

export default function AppError() {
  return (
    <main className="mx-auto flex w-full max-w-4xl flex-col items-start gap-4 p-6">
      <p role="alert">Não foi possível falar com o servidor. Ele pode estar iniciando.</p>
      <button
        type="button"
        onClick={() => window.location.reload()}
        className={secondaryButtonClass}
      >
        Tentar novamente
      </button>
    </main>
  );
}
