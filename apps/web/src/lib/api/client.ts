import createClient from "openapi-fetch";
import type { paths } from "./schema";

/** Cliente do navegador, sempre pelo proxy same-origin. */
export const api = createClient<paths>({ baseUrl: globalThis.location?.origin });

api.use({
  async onRequest({ request }) {
    if (request.method !== "GET") {
      request.headers.set("X-XSRF-TOKEN", await csrfToken());
    }
  },
});

async function csrfToken() {
  if (!readCsrfCookie()) {
    await fetch("/api/v1/auth/csrf");
  }
  return readCsrfCookie() ?? "";
}

function readCsrfCookie() {
  return document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]+)/)?.[1];
}
