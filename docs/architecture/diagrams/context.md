# context

Diagrama conceitual; não substitui constraints, cardinalidades físicas e contratos por slice.

```mermaid
flowchart TD
 U[Usuário autorizado] --> W[Next.js PWA / Vercel]
 W --> A[Spring Boot / Render]
 A --> DB[(Neon PostgreSQL)]
 A --> FX[Frankfurter]
 A --> GO[Google OIDC / Gmail]
 CI[GitHub Actions] --> A
 CI --> DB
 CI --> R2[(R2 criptografado)]
```
