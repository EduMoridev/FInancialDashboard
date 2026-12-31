# auth-sequence

Diagrama conceitual; não substitui constraints, cardinalidades físicas e contratos por slice.

```mermaid
sequenceDiagram
 participant U as Browser
 participant W as Next proxy
 participant S as Spring Security
 participant P as PostgreSQL
 U->>W: Login or Google OIDC
 W->>S: Same-origin proxy
 S->>S: Verify identity and allowlist
 S->>P: Rotate and persist session
 S-->>W: Secure HttpOnly cookie
 W-->>U: Dashboard
 U->>W: Authenticated query
 W->>S: Forward cookie
 S->>P: Validate session and ownership
 S-->>U: no-store response via proxy
```
