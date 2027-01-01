# delete-restore

Diagrama conceitual; não substitui constraints, cardinalidades físicas e contratos por slice.

```mermaid
flowchart TD
 A[Solicitar exclusão] --> B[Validar dependências e ownership]
 B --> C{Tem efeito financeiro?}
 C -->|Sim| D[Compensar journal atomicamente]
 C -->|Não| E[Soft delete]
 D --> E
 E --> F[Lixeira e auditoria]
 F --> G{Restaurar?}
 G -->|Sim| H[Revalidar e relançar se aplicável]
 G -->|Remover recuperabilidade| I[Preservar ledger e trilha mínima]
```
