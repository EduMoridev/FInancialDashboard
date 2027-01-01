import { afterEach, describe, expect, it, vi } from "vitest";
import { formatDate, formatMoney, today } from "./format";

// O Intl separa o símbolo do valor com espaço não separável.
const money = (value: string) => formatMoney({ value, currency: "BRL" }).replace(/\u00a0/g, " ");

describe("format", () => {
  afterEach(() => vi.useRealTimers());

  it("mostra o valor exato, mesmo acima da precisão de Number", () => {
    expect(money("1250.00")).toBe("R$ 1.250,00");
    expect(money("-150.00")).toBe("-R$ 150,00");
    expect(money("9007199254740993.01")).toBe("R$ 9.007.199.254.740.993,01");
  });

  it("não desloca a data para o dia anterior", () => {
    expect(formatDate("2026-12-31")).toBe("31/12/2026");
  });

  it("usa o dia de Brasília, não o de UTC", () => {
    vi.useFakeTimers({ now: new Date("2027-01-01T01:00:00Z") });
    expect(today()).toBe("2026-12-31");
  });
});
