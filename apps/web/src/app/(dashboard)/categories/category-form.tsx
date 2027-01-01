"use client";

import { useState, type FormEvent } from "react";
import { inputClass, primaryButtonClass } from "@/components/ui/classes";
import { api } from "@/lib/api/client";
import { useSubmission } from "@/lib/use-submission";
import { categoryTypes, type Category, type CategoryType } from "./category-types";
import { ParentSelect } from "./parent-select";

export function CategoryForm({ parents }: { parents: Category[] }) {
  const [type, setType] = useState<CategoryType>("EXPENSE");
  const { pending, submit, message } = useSubmission();

  async function create(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    const name = event.currentTarget.elements.namedItem("name") as HTMLInputElement;
    const status = await submit(
      () =>
        api.POST("/api/v1/categories", {
          body: { name: name.value, type, parentId: String(fields.get("parentId")) || undefined },
        }),
      { 201: "Categoria criada." },
    );
    if (status === 201) {
      // Tipo e categoria principal ficam, para cadastrar várias em seguida.
      name.value = "";
      name.focus();
    }
  }

  return (
    <div className="mt-4">
      <details className="group">
        <summary className={`${primaryButtonClass} cursor-pointer group-open:bg-surface-2 group-open:text-foreground`}>
          Nova categoria
        </summary>
        <form onSubmit={create} className="mt-4 grid gap-4 sm:grid-cols-2">
          <label className="flex flex-col gap-1 text-sm">
            Tipo
            <select
              value={type}
              onChange={(event) => setType(event.target.value as CategoryType)}
              className={inputClass}
            >
              {Object.entries(categoryTypes).map(([value, label]) => (
                <option key={value} value={value}>
                  {label}
                </option>
              ))}
            </select>
          </label>
          {/* A chave limpa a escolha quando o tipo muda. */}
          <ParentSelect key={type} categories={parents.filter((parent) => parent.type === type)} />
          <label className="flex flex-col gap-1 text-sm sm:col-span-2">
            Nome
            <input name="name" required maxLength={100} autoComplete="off" className={inputClass} />
          </label>
          <button
            type="submit"
            disabled={pending}
            className={`${primaryButtonClass} justify-self-start sm:col-span-2`}
          >
            {pending ? "Criando…" : "Criar categoria"}
          </button>
        </form>
      </details>
      {message}
    </div>
  );
}
