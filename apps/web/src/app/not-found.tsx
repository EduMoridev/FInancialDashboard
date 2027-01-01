import Link from "next/link";
import { linkClass } from "@/components/ui/classes";

export default function NotFound() {
  return (
    <main className="mx-auto w-full max-w-4xl p-6">
      <h1 className="text-2xl font-semibold tracking-tight">Página não encontrada</h1>
      <Link href="/" className={linkClass}>
        Voltar ao início
      </Link>
    </main>
  );
}
