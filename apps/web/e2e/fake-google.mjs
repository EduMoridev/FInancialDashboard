// MOCK do Google e do Gmail para os testes E2E: autoriza sempre a mesma conta, assina o id_token com chave própria e
// guarda o último e-mail em vez de enviar.
import { createSign, generateKeyPairSync } from "node:crypto";
import { createServer } from "node:http";
import { json as readJson } from "node:stream/consumers";

const { publicKey, privateKey } = generateKeyPairSync("rsa", { modulusLength: 2048 });
const account = { sub: "sub-ficticio", email: process.env.APP_ALLOWED_EMAIL, email_verified: true };
let nonce;
let lastEmail = "";

function idToken() {
  const encode = (value) => Buffer.from(JSON.stringify(value)).toString("base64url");
  const now = Math.floor(Date.now() / 1000);
  const claims = { ...account, nonce, iss: "https://accounts.google.com", aud: process.env.GOOGLE_CLIENT_ID };
  const content = `${encode({ alg: "RS256", kid: "ficticia" })}.${encode({ ...claims, iat: now, exp: now + 300 })}`;
  return `${content}.${createSign("RSA-SHA256").update(content).sign(privateKey, "base64url")}`;
}

const json = {
  "/token": () => ({ access_token: "ficticio", token_type: "Bearer", scope: "openid email", id_token: idToken() }),
  "/jwks": () => ({ keys: [{ ...publicKey.export({ format: "jwk" }), kid: "ficticia", alg: "RS256", use: "sig" }] }),
  "/userinfo": () => account,
  "/last-email": () => ({ text: lastEmail }),
};

createServer(async (request, response) => {
  const url = new URL(request.url, "http://127.0.0.1");
  if (url.pathname === "/authorize") {
    nonce = url.searchParams.get("nonce");
    const back = new URL(url.searchParams.get("redirect_uri"));
    back.search = new URLSearchParams({ code: "ficticio", state: url.searchParams.get("state") }).toString();
    response.writeHead(302, { location: back.href }).end();
  } else if (url.pathname === "/send") {
    const message = Buffer.from((await readJson(request)).raw, "base64url").toString();
    lastEmail = Buffer.from(message.split("\r\n\r\n")[1], "base64").toString();
    response.writeHead(200, { "content-type": "application/json" }).end('{"id":"1"}');
  } else {
    const body = json[url.pathname]?.();
    response.writeHead(body ? 200 : 404, { "content-type": "application/json" }).end(JSON.stringify(body ?? {}));
  }
}).listen(9100, "127.0.0.1");
