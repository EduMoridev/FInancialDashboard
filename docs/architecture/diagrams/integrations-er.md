# integrations-er

Diagrama conceitual; não substitui constraints, cardinalidades físicas e contratos por slice.

```mermaid
erDiagram
 USER ||--o{ RECURRENCE_RULE : owns
 RECURRENCE_RULE ||--o{ RECURRENCE_OCCURRENCE : generates
 RECURRENCE_RULE ||--o{ RECURRENCE_EXCEPTION : overrides
 RECURRENCE_OCCURRENCE ||--o| TRANSACTION : creates
 IMPORT_PROFILE ||--o{ IMPORT_BATCH : parses
 ACCOUNT ||--o{ IMPORT_BATCH : receives
 IMPORT_BATCH ||--o{ IMPORT_ITEM : contains
 IMPORT_ITEM ||--o{ IMPORT_MATCH : matches
 CATEGORY ||--o{ CATEGORIZATION_RULE : classifies
 USER ||--o{ FORECAST_SCENARIO : owns
 FORECAST_SCENARIO o|--o{ SIMULATION : contains
 SIMULATION ||--o{ SIMULATION_ITEM : models
 USER ||--o{ NOTIFICATION : receives
 NOTIFICATION ||--o{ NOTIFICATION_DELIVERY : delivers
 USER ||--|| NOTIFICATION_PREFERENCE : configures
```
