# jobs-backup

Diagrama conceitual; não substitui constraints, cardinalidades físicas e contratos por slice.

```mermaid
flowchart TD
 A[Scheduler externo ou startup] --> B[Claim job com lease]
 B --> C[Executar trabalho real idempotente]
 C --> D{Sucesso?}
 D -->|Sim| E[Persistir conclusão]
 D -->|Não| F[Retry limitado / falha visível]
 G[CI backup diário] --> H[pg_dump TLS]
 H --> I[age + SHA-256]
 I --> J[R2 privado]
 J --> K[Restore isolado mensal]
```
