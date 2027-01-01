# Changelog

## [Unreleased]

- F06, fatia 2: pagamentos e recebimentos, inteiros ou em partes e por contas diferentes, com correção e estorno na data original, "já foi paga" no cadastro e aviso quando a conta teve um ajuste de saldo depois. O valor máximo de uma transação passa a ser 999.999.999.999,99.
- F06, fatia 1: receitas e despesas com vencimento, categoria, conta sugerida e prazo calculado pelas datas; lista em páginas, edição, cancelamento e tela `/transactions`. Ainda sem pagamentos, então nenhum saldo muda.
- F05: categorias e subcategorias de receita e despesa, com nome único entre as ativas, sem ciclos, arquivo no lugar de exclusão e tela `/categories`.
- F04, fatia 2: ajuste de saldo por lançamento identificado, edição de nome e tipo, arquivo só com saldo zero e recusa, no PostgreSQL, de lançamento em conta arquivada.
- F04, fatia 1: contas corrente, poupança e investimento com saldo inicial datado, saldo calculado pelo ledger, alerta de saldo negativo e tela `/accounts`.
- Tema escuro do protótipo em todas as telas, com fontes Inter e Space Grotesk servidas pelo próprio site, controles de 44 px e página 404 própria.
- F03, fatia 2: operações financeiras executadas uma única vez por chave de idempotência.
- F03, fatia 1: `Money` exato por moeda e ledger de partidas dobradas, com estorno e com equilíbrio, dono, moeda e imutabilidade garantidos no PostgreSQL.
- Especificação de planejamento v1.0 consolidada em 2026-12-03.
- Nenhuma release de software criada por este pacote; iniciar F01 e seguir roadmap.
- F02: troca do código do Google e envio pelo Gmail limitados a 15 segundos, e uma chamada a menos por login; testes das chamadas e das falhas do Google e do Gmail.
- F02, fatia 4: recuperação de senha por link de uso único enviado pela API do Gmail (perfil `gmail`); em desenvolvimento, o e-mail aparece no log.
- F02, fatia 3: login com Google por vínculo feito em Configurações, desligado até existirem credenciais (perfil `google`).
- F02, fatia 2: lista e encerramento de sessões, limite de 24 horas, tempo de inatividade configurável, `traceId` nos erros e testes E2E com Playwright no workflow `e2e`.
- F02, fatia 1: conta única por allowlist, login e logout por e-mail e senha com sessão no PostgreSQL, CSRF, limite de tentativas, contrato OpenAPI com tipos gerados, proxy same-origin e tela de login neutra.
- F01: monorepo `apps/api` (Spring Boot 4.2.1, Java 25, Modulith 2.2.0, Flyway, JPA) e `apps/web` (Next 16.5.3, React 19.3.1, TypeScript strict, Tailwind 4.3.5), PostgreSQL 18 via `docker-compose.yml`, workflows `api-ci` e `web-ci` por caminho.
