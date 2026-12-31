# invoice-lifecycle

Diagrama conceitual; não substitui constraints, cardinalidades físicas e contratos por slice.

```mermaid
stateDiagram-v2
 [*] --> OPEN
 OPEN --> CLOSED: close cycle
 CLOSED --> PARTIALLY_PAID: partial payment
 CLOSED --> PAID: full payment
 PARTIALLY_PAID --> PAID: remaining paid
 PARTIALLY_PAID --> ROLLED: move existing debt
 CLOSED --> ROLLED: outstanding debt transferred
 PAID --> [*]
 ROLLED --> [*]
```
