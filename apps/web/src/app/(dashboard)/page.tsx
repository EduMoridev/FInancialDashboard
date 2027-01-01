import Link from "next/link";

export default function HomePage() {
  return (
    <>
      <h1 className="text-2xl font-semibold tracking-tight">Início</h1>
      <p className="mt-2 text-muted">
        Registre receitas e despesas em{" "}
        <Link href="/transactions" className="text-accent underline underline-offset-4">
          transações
        </Link>
        , acompanhe o saldo das suas{" "}
        <Link href="/accounts" className="text-accent underline underline-offset-4">
          contas
        </Link>{" "}
        e organize tudo em{" "}
        <Link href="/categories" className="text-accent underline underline-offset-4">
          categorias
        </Link>
        .
      </p>
    </>
  );
}
