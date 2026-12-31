"use client";

export default function DashboardError() {
  return (
    <main className="mx-auto flex w-full max-w-3xl flex-col items-start gap-4 p-6">
      <p role="alert">Não foi possível falar com o servidor. Ele pode estar iniciando.</p>
      <button
        type="button"
        onClick={() => window.location.reload()}
        className="rounded-md border border-neutral-500 px-4 py-2 font-medium"
      >
        Tentar novamente
      </button>
    </main>
  );
}
