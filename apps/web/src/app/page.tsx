// Layout neutro da fundação (F01). Identidade visual pendente (P-01): não inventar design.
export default function HomePage() {
  return (
    <main className="mx-auto flex min-h-dvh w-full max-w-3xl flex-col justify-center gap-4 p-6 sm:p-10">
      <h1 className="text-2xl font-semibold tracking-tight">Financial Dashboard</h1>
      <p className="text-neutral-600">
        Fundação técnica da aplicação. Os módulos financeiros serão entregues por fatias verticais.
      </p>
      <p role="status" className="text-sm text-neutral-500">
        Estado: fundação em construção.
      </p>
    </main>
  );
}
