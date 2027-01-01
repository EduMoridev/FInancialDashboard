# PRD — Gestão financeira pessoal

## Propósito e sucesso

Centralizar finanças privadas, conhecer patrimônio e disponibilidade, controlar compromissos, planejar consumo e antecipar déficits. Produto pessoal e de portfólio; não movimenta dinheiro real em bancos, não executa pagamentos externos nem oferece aconselhamento automatizado. Sucesso: usuário autorizado consegue cadastrar/importar movimentações, reconciliar saldos, acompanhar crédito, metas, dívidas e gerar relatórios consistentes, com recuperação testada.

## Escopo

Web responsiva e PWA instalável online; proprietário único, cadastro fechado; arquitetura apta a múltiplos usuários no futuro. BRL é moeda funcional; todas as moedas do fornecedor, com histórico e taxa manual. Dados manuais ou CSV; nenhuma integração bancária automática. Investimentos apenas patrimoniais por conta/classe; ativos individuais futuros. Dashboard por caixa, consumo e compromissos claramente separados. Ver catálogo e registro de decisões para requisitos exaustivos.

## Jornadas

Onboarding privado → contas/saldos de abertura → categorias → transações/importação → pagamentos/transferências → crédito/faturas → planejamento → análise → alertas → exportação/backup. Cada etapa deve ser funcional isoladamente após suas dependências.

## Não objetivos

SaaS, cobrança, organizações, permissões complexas, compartilhamento, Open Finance, IA, offline com edição/sincronização, carteira detalhada de ativos, 2FA inicial, microsserviços e streaming em tempo real.

## Requisitos não funcionais

| ID | Critério |
|---|---|
| RNF-001 | HTTPS produção, autenticação e autorização por proprietário |
| RNF-002 | Precisão decimal monetária sem ponto flutuante binário no domínio |
| RNF-003 | Atomicidade, idempotência e integridade de lançamentos |
| RNF-004 | Privacidade, logs sanitizados, dados fictícios em testes |
| RNF-005 | Responsividade desktop/tablet/mobile; WCAG 2.2 AA como objetivo |
| RNF-006 | Modularidade, documentação, contratos e migrações versionadas |
| RNF-007 | Docker local, backups automáticos e exportação portátil |
| RNF-008 | Auditoria e observabilidade; disponibilidade de melhor esforço |
| RNF-009 | Internacionalização futura e isolamento por proprietário |
| RNF-010 | Navegadores modernos; instalação conforme suporte de plataforma |

Metas propostas, a medir com servidor aquecido: leitura simples p95 300ms, cadastro 500ms, histórico 500ms, indicadores 1s, previsão 30 dias 2s, PDF 5s, CSV de 1.000 linhas 15s. Web LCP 2,5s, INP 200ms, CLS 0,1 como objetivos; não incluem cold start nem constituem SLA.

## Aceitação de lançamento

Todas as features v1 aprovadas, invariantes testadas, autenticação fechada, deploy e recuperação verificados, documentação e demonstração com dados fictícios, pendências impeditivas resolvidas. A interface original é dependência visual; não presumir estilo definitivo.
