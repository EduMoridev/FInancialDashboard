# credit-er

Diagrama conceitual; não substitui constraints, cardinalidades físicas e contratos por slice.

```mermaid
erDiagram
 USER ||--o{ CREDIT_CARD : owns
 ACCOUNT ||--o{ CREDIT_CARD : pays
 CREDIT_CARD ||--o{ CARD_BILLING_RULE : versions
 CREDIT_CARD ||--o{ CARD_PURCHASE : records
 CREDIT_CARD ||--o{ CREDIT_CARD_INVOICE : cycles
 CARD_PURCHASE ||--|{ INSTALLMENT : splits
 CREDIT_CARD_INVOICE ||--o{ INSTALLMENT : includes
 CREDIT_CARD_INVOICE ||--o{ INVOICE_PAYMENT : receives
 ACCOUNT ||--o{ INVOICE_PAYMENT : pays
 CREDIT_CARD_INVOICE ||--o{ INVOICE_ADJUSTMENT : adjusts
 CARD_PURCHASE ||--o{ CARD_REFUND : reverses
 INVOICE_PAYMENT ||--|| JOURNAL_ENTRY : posts
```
