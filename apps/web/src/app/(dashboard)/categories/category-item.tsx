"use client";

import { useState, type FormEvent } from "react";
import { inputClass, secondaryButtonClass } from "@/components/ui/classes";
import { api } from "@/lib/api/client";
import { useSubmission } from "@/lib/use-submission";
import type { Category } from "./category-types";
import { ParentSelect } from "./parent-select";

/** @param parents categorias principais que podem receber esta */
export function CategoryItem({
  category,
  parent,
  parents,
  subcategories,
}: {
  category: Category;
  parent?: Category;
  parents: Category[];
  subcategories: "none" | "archived" | "active";
}) {
  // A versão acompanha os campos, e não a página: uma atualização da página não pode liberar texto antigo.
  const [version, setVersion] = useState(category.version);
  const edit = useSubmission();
  const archive = useSubmission();
  const path = { id: category.id };

  async function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    await edit.submit(
      async () => {
        const result = await api.PATCH("/api/v1/categories/{id}", {
          params: { path },
          body: { name: String(fields.get("name")), parentId: String(fields.get("parentId") ?? "") || undefined, version },
        });
        if (result.data) {
          setVersion(result.data.version);
        }
        return result;
      },
      { 200: "Categoria atualizada." },
    );
  }

  return (
    <li className={parent && "ml-4 border-l border-border pl-4"}>
      <details className="py-1">
        <summary className="flex min-h-11 cursor-pointer items-center justify-between gap-4 rounded-xl focus-visible:outline-2 focus-visible:outline-accent">
          <span className={`min-w-0 wrap-anywhere ${parent ? "" : "font-medium"}`}>
            {category.name}
            {parent && <span className="sr-only">, subcategoria de {parent.name}</span>}
          </span>{" "}
          <span className="text-sm text-accent underline underline-offset-4">Editar</span>
        </summary>
        <div className="pt-2 pb-6">
          <form onSubmit={save} aria-label={`Editar ${category.name}`} className="grid gap-4 sm:grid-cols-2">
            <label className="flex min-w-0 flex-col gap-1 text-sm">
              Nome
              <input
                name="name"
                required
                maxLength={100}
                autoComplete="off"
                defaultValue={category.name}
                className={inputClass}
              />
            </label>
            {subcategories === "none" ? (
              <ParentSelect categories={parents} defaultValue={category.parentId ?? ""} />
            ) : (
              <p className="self-end text-sm text-muted">Tem subcategorias, então não pode ficar dentro de outra.</p>
            )}
            <button
              type="submit"
              disabled={edit.pending}
              className={`${secondaryButtonClass} justify-self-start sm:col-span-2`}
            >
              {edit.pending ? "Salvando…" : "Salvar"}
            </button>
          </form>
          {edit.message}
          {subcategories === "active" ? (
            <p className="mt-4 text-sm text-muted">Para arquivar, antes arquive ou mova as subcategorias.</p>
          ) : (
            <details className="mt-4">
              <summary className={`${secondaryButtonClass} cursor-pointer`}>Arquivar…</summary>
              <p className="mt-4 text-sm">
                A categoria deixa de aparecer em novos lançamentos. <strong>Não é possível desfazer.</strong>
              </p>
              <button
                type="button"
                disabled={archive.pending}
                onClick={() =>
                  archive.submit(() => api.DELETE("/api/v1/categories/{id}", { params: { path } }), {
                    204: "Categoria arquivada.",
                  })
                }
                className={`${secondaryButtonClass} mt-4`}
              >
                {archive.pending ? "Arquivando…" : "Arquivar definitivamente"}
              </button>
            </details>
          )}
          {archive.message}
        </div>
      </details>
    </li>
  );
}
