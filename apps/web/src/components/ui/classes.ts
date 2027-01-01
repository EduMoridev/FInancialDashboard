// Estilos compartilhados do tema do protótipo (docs/design/DESIGN_SYSTEM.md). Todo controle tem 44 px de altura.
const focus = "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent";
const button = `inline-flex min-h-11 items-center justify-center rounded-xl font-medium active:opacity-80 disabled:opacity-60 ${focus}`;

export const inputClass = `min-h-11 rounded-xl border border-control bg-background px-3 py-2 text-base disabled:opacity-60 ${focus}`;
export const primaryButtonClass = `${button} bg-primary px-4 text-background enabled:hover:bg-white`;
export const secondaryButtonClass = `${button} border border-control px-3 text-sm hover:bg-surface-2`;
export const linkClass = `inline-flex min-h-11 items-center text-sm text-accent underline underline-offset-4 ${focus}`;
export const panelClass = "rounded-2xl border border-border bg-surface/85 p-4 sm:p-7";
