import type { ReactNode } from "react";
import { panelClass } from "@/components/ui/classes";

/** Moldura das telas sem sessão. */
export function AuthPage({ title, children }: { title: string; children: ReactNode }) {
  return (
    <main className="mx-auto flex min-h-dvh w-full max-w-md flex-col justify-center p-3">
      <div className={`${panelClass} flex flex-col gap-6`}>
        <h1 className="text-2xl font-semibold tracking-tight">{title}</h1>
        {children}
      </div>
    </main>
  );
}
