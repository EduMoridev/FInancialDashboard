import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import HomePage from "./page";

describe("HomePage (fundação)", () => {
  it("renderiza o título e o estado neutro da fundação", () => {
    render(<HomePage />);

    screen.getByRole("heading", { level: 1, name: "Financial Dashboard" });
    expect(screen.getByRole("status").textContent).toContain("fundação em construção");
  });
});
