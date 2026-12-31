import { cleanup, fireEvent, render } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { IdleLock } from "./idle-lock";

const reload = vi.fn();
const minute = 60_000;

describe("IdleLock", () => {
  beforeEach(() => {
    vi.useFakeTimers();
    vi.stubGlobal("location", { reload });
    render(<IdleLock minutes={5} />);
  });
  afterEach(() => {
    cleanup();
    vi.useRealTimers();
    vi.unstubAllGlobals();
    vi.resetAllMocks();
  });

  it("recarrega a página quando o tempo sem uso termina", () => {
    vi.advanceTimersByTime(5 * minute);
    expect(reload).not.toHaveBeenCalled();

    vi.advanceTimersByTime(15_000);
    expect(reload).toHaveBeenCalled();
  });

  it("recomeça a contagem a cada uso", () => {
    vi.advanceTimersByTime(4 * minute);
    fireEvent.keyDown(window);
    vi.advanceTimersByTime(4 * minute);

    expect(reload).not.toHaveBeenCalled();
  });

  it("não reabre a tela com o primeiro movimento depois da suspensão", () => {
    // Durante a suspensão o relógio anda, mas os temporizadores não.
    vi.setSystemTime(Date.now() + 60 * minute);
    fireEvent.pointerMove(window);

    expect(reload).toHaveBeenCalledOnce();
  });

  it("considera o uso feito em outra aba", () => {
    vi.advanceTimersByTime(4 * minute);
    localStorage.setItem("last-activity", String(Date.now()));
    vi.advanceTimersByTime(4 * minute);
    expect(reload).not.toHaveBeenCalled();

    vi.advanceTimersByTime(2 * minute);
    expect(reload).toHaveBeenCalled();
  });

  it("não reabre a tela se a sessão terminou enquanto outra aba estava parada", () => {
    localStorage.setItem("last-activity", String(Date.now() - 6 * minute));
    fireEvent.pointerMove(window);

    expect(reload).toHaveBeenCalledOnce();
    expect(Number(localStorage.getItem("last-activity"))).toBe(Date.now() - 6 * minute);
  });
});
