# roadmap

Diagrama conceitual; não substitui constraints, cardinalidades físicas e contratos por slice.

```mermaid
flowchart TD
 A[0.1 Foundation] --> B[0.2 Core]
 B --> C[0.3 Credit]
 B --> D[0.4 Integration]
 B --> E[0.5 Planning]
 B --> F[0.6 Debt]
 C --> G[0.7 Intelligence]
 D --> G
 E --> G
 F --> G
 G --> H[0.8 Automation PWA]
 H --> I[0.9 Hardening]
 I --> J[1.0 Stable]
```
