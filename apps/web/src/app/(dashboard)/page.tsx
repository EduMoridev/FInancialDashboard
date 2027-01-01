import Link from "next/link";

export default function HomePage() {
  return (
    <>
      <h1 className="text-2xl font-semibold tracking-tight">Início</h1>
      <p className="mt-2 text-neutral-600">
        Cadastre e acompanhe o saldo das suas{" "}
        <Link href="/accounts" className="underline underline-offset-4">
          contas
        </Link>
        .
      </p>
    </>
  );
}
