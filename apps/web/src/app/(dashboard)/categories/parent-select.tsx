import { inputClass } from "@/components/ui/classes";
import type { Category } from "./category-types";

export function ParentSelect({ categories, defaultValue }: { categories: Category[]; defaultValue?: string }) {
  return (
    <label className="flex min-w-0 flex-col gap-1 text-sm">
      Dentro de
      <select name="parentId" defaultValue={defaultValue} className={inputClass}>
        <option value="">Nenhuma: é uma categoria principal</option>
        {categories.map((category) => (
          <option key={category.id} value={category.id}>
            {category.name}
          </option>
        ))}
      </select>
    </label>
  );
}
