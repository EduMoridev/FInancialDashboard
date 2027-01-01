import type { components } from "@/lib/api/schema";
import { formatMoney } from "@/lib/format";

export function Balance({ money, className }: { money: components["schemas"]["MoneyResponse"]; className: string }) {
  const negative = money.value.startsWith("-");
  return (
    <>
      <p className={`font-display font-semibold tabular-nums wrap-anywhere ${className} ${negative ? "text-danger" : ""}`}>
        {formatMoney(money)}
      </p>
      {negative && <p className="text-sm text-danger">Saldo negativo</p>}
    </>
  );
}
