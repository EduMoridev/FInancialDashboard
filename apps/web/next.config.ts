import type { NextConfig } from "next";
import { backendUrl } from "./src/config/backend";

const nextConfig: NextConfig = {
  poweredByHeader: false,
  // Proxy same-origin: o navegador nunca fala direto com a API (SECURITY.md).
  async rewrites() {
    return ["/api/v1/:path*", "/oauth2/authorization/:path*", "/login/oauth2/code/:path*"].map((source) => ({
      source,
      destination: `${backendUrl}${source}`,
    }));
  },
  async headers() {
    return [
      {
        source: "/:path*",
        headers: [
          { key: "Content-Security-Policy", value: "frame-ancestors 'none'; base-uri 'self'; object-src 'none'" },
          { key: "X-Frame-Options", value: "DENY" },
          { key: "X-Content-Type-Options", value: "nosniff" },
          { key: "Referrer-Policy", value: "strict-origin-when-cross-origin" },
          { key: "Permissions-Policy", value: "camera=(), microphone=(), geolocation=()" },
        ],
      },
    ];
  },
};

export default nextConfig;
