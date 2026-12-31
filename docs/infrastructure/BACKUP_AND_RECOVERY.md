# Backup, recuperação e portabilidade

Objetivos RPO 24h e RTO 4h (melhor esforço, sem SLA). GitHub Actions diário, independente de Render, `pg_dump -Fc` com versão compatível, TLS e role restrita; age com chave pública; SHA-256 do ciphertext; upload bucket privado R2; confirmar checksum e tamanho, registrar timestamp/status sem dados financeiros. Não guardar dump em Git ou artefatos públicos. Arquivo temporário em runner efêmero, limpar ao final; evitar logs de conexão. Retenção 7 diários, 4 semanais, 12 mensais (até 23 cópias completas), backup extraordinário antes de migração crítica. Não apagar último backup válido; usar prefixos/retention e alerta de uso. Franquia R2 a confirmar; não prometer custo zero. Chave privada offline com cópia segura; nunca no repositório. Teste mensal de restauração em PostgreSQL isolado requer procedimento seguro para disponibilizar chave, não colocar chave privada no CI por padrão. Registrar teste e duração.

## Procedimento de restauração

1. Identificar incidente, congelar escritas se necessário, obter autorização do proprietário.
2. Selecionar último backup válido, baixar e comparar SHA-256; descriptografar local seguro.
3. Restaurar em banco isolado com `pg_restore --no-owner` conforme privilégios; validar schema, migrações, contagem, journals balanceados, saldos e vínculos.
4. Validar smoke tests e revogar sessões/tokens antigos quando necessário. Documentar perda estimada e tempo.
5. Somente após aprovação, apontar produção ao banco recuperado; preservar backup prévio e plano de rollback. Apagar arquivos temporários com cuidado.

## Exportação do usuário

Reautenticação recente; ZIP sob demanda, sem cópia permanente; manifest.json com schemaVersion, exportedAt, arquivos e SHA-256. JSON decimal strings, UUID e datas ISO. Arquivos: accounts, transactions, payments, transfers, credit-cards, invoices, categories, budgets, goals, debts, investments, recurrences, exchange-rates, ledger, settings; incluir demais registros financeiros necessários (parcelas, snapshots, avaliações, reservas, simulações, auditoria mínima recuperável) e referências estáveis. Excluir senhas, tokens, credenciais, sessões e segredos. Exportação completa é portabilidade, não implica importador de restore de usuário na v1; restauração operacional via backup. Avisar que ZIP contém dados sensíveis e usuário deve protegê-lo.
