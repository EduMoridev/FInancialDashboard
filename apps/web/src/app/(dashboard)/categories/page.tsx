import type { Metadata } from "next";
import { load, serverApi } from "@/lib/api/server";
import { CategoryForm } from "./category-form";
import { CategoryItem } from "./category-item";
import { categoryTypes, type CategoryType } from "./category-types";

export const metadata: Metadata = { title: "Categorias · Financial Dashboard" };

const groups: [CategoryType, string][] = [
  ["EXPENSE", "Despesas"],
  ["INCOME", "Receitas"],
];

export default async function CategoriesPage() {
  const api = await serverApi();
  const categories = await load(api.GET("/api/v1/categories"));
  const active = categories.filter((category) => !category.archived);
  const archived = categories.filter((category) => category.archived);
  // A API manda null no primeiro nível, e não a ausência do campo.
  const roots = active.filter((category) => !category.parentId);

  return (
    <>
      <h1 className="text-2xl font-semibold tracking-tight">Categorias</h1>
      <CategoryForm parents={roots} />
      {groups.map(([type, title]) => {
        const parents = roots.filter((root) => root.type === type);
        return (
          <section key={type} aria-labelledby={`${type}-title`} className="mt-10">
            <h2 id={`${type}-title`} className="text-lg font-semibold">
              {title}
            </h2>
            {parents.length === 0 ? (
              <p className="mt-2 text-muted">Nenhuma categoria ainda.</p>
            ) : (
              // Uma lista só: mover uma categoria não fecha a edição nem apaga o aviso de sucesso.
              <ul aria-labelledby={`${type}-title`} className="mt-3">
                {parents
                  .flatMap((root) => [root, ...active.filter((category) => category.parentId === root.id)])
                  .map((category) => {
                    const children = categories.filter((other) => other.parentId === category.id);
                    return (
                      <CategoryItem
                        key={category.id}
                        category={category}
                        parent={parents.find((root) => root.id === category.parentId)}
                        parents={parents.filter((root) => root.id !== category.id)}
                        subcategories={
                          children.some((child) => !child.archived) ? "active" : children.length > 0 ? "archived" : "none"
                        }
                      />
                    );
                  })}
              </ul>
            )}
          </section>
        );
      })}
      {archived.length > 0 && (
        <section aria-labelledby="archived-title" className="mt-10">
          <h2 id="archived-title" className="text-lg font-semibold">
            Arquivadas
          </h2>
          <ul aria-labelledby="archived-title" className="mt-3 space-y-2 text-muted">
            {archived.map((category) => (
              <li key={category.id} className="wrap-anywhere">
                {category.name} <span className="text-sm">({categoryTypes[category.type].toLowerCase()})</span>
              </li>
            ))}
          </ul>
        </section>
      )}
    </>
  );
}
