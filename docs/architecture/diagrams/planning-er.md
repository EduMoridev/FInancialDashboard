# planning-er

Diagrama conceitual; não substitui constraints, cardinalidades físicas e contratos por slice.

```mermaid
erDiagram
 USER ||--o{ BUDGET_RULE : defines
 BUDGET_RULE ||--o{ BUDGET_PERIOD : generates
 BUDGET_RULE ||--o{ BUDGET_THRESHOLD : defines
 BUDGET_PERIOD ||--o{ BUDGET_ADJUSTMENT : adjusts
 BUDGET_PERIOD ||--o{ BUDGET_ALERT : triggers
 USER ||--o{ GOAL : owns
 GOAL ||--o{ GOAL_ALLOCATION : reserves
 ACCOUNT ||--o{ GOAL_ALLOCATION : holds
 GOAL ||--o{ GOAL_MOVEMENT : records
 GOAL ||--o| GOAL_CONTRIBUTION_PLAN : plans
 USER ||--o{ DEBT : owns
 DEBT ||--o{ DEBT_SCHEDULE : versions
 DEBT_SCHEDULE ||--|{ DEBT_INSTALLMENT : contains
 DEBT_INSTALLMENT ||--o{ DEBT_PAYMENT : receives
 DEBT ||--o{ DEBT_AMORTIZATION : amortizes
 ACCOUNT ||--o{ INVESTMENT_VALUATION : values
 ACCOUNT ||--o{ INVESTMENT_ALLOCATION : allocates
 ACCOUNT ||--o{ INVESTMENT_RETURN : receives
```
