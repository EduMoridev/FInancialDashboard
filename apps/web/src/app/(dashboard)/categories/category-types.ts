import type { components } from "@/lib/api/schema";

export type Category = components["schemas"]["CategoryResponse"];
export type CategoryType = Category["type"];

export const categoryTypes: Record<CategoryType, string> = {
  EXPENSE: "Despesa",
  INCOME: "Receita",
};
