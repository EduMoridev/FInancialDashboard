# import-flow

Diagrama conceitual; não substitui constraints, cardinalidades físicas e contratos por slice.

```mermaid
flowchart TD
 A[CSV upload] --> B[Parser por instituição ou genérico]
 B --> C[Normalizar]
 C --> D[Detectar candidatos duplicados]
 D --> E[Categorizar e revisar]
 E --> F{Confirmar?}
 F -->|Não| G[Cancelar / expirar]
 F -->|Sim| H[Commit atômico idempotente]
 H --> I[Excluir CSV bruto]
 I --> J[Resultado e conciliação]
```
