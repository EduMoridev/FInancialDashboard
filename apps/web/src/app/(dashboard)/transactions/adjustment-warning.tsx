import { formatDate } from "@/lib/format";
import type { Account } from "./transaction-labels";

/** O ajuste igualou o saldo ao do banco: mexer em algo até essa data pode contar duas vezes. */
export function AdjustmentWarning({ account, date }: { account?: Account; date: string }) {
  // As datas vêm como AAAA-MM-DD, que em texto já ficam em ordem.
  if (!account?.lastAdjustmentDate || !date || date > account.lastAdjustmentDate) {
    return null;
  }
  return (
    <p role="status" className="mt-2 text-sm sm:col-span-2">
      <strong>Atenção:</strong> o saldo de {account.name} foi ajustado em {formatDate(account.lastAdjustmentDate)}. Se
      este valor já estava no saldo que você informou, confira o saldo da conta depois de salvar.
    </p>
  );
}
