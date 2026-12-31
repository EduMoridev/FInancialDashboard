// A ordem importa: o Edge também se declara Chrome, e o Chrome também se declara Safari.
const browsers = { Edg: "Edge", Firefox: "Firefox", Chrome: "Chrome", Safari: "Safari" };
const systems = { Windows: "Windows", Android: "Android", iPhone: "iPhone", iPad: "iPad", Macintosh: "Mac", Linux: "Linux" };

export function describeDevice(userAgent = "") {
  const find = (names: Record<string, string>) => Object.entries(names).find(([key]) => userAgent.includes(key))?.[1];
  return [find(browsers) ?? "Navegador desconhecido", find(systems)].filter(Boolean).join(" · ");
}
