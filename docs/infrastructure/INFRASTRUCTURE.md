# Infraestrutura e operações

## Topologia aprovada

Vercel Hobby Next.js + proxy same-origin; Render Free Docker Java inclusive produção; Neon Free PostgreSQL; R2 privado para backups; GitHub Actions CI/deploy/jobs/backup; Frankfurter e Google OAuth; Gmail pessoal condicional. Subdomínios gratuitos, sem domínio próprio. Custo pretendido R$0, não garantido: verificar franquias, cobrança excedente, condições de conta e versões antes de ativar. Não contratar serviços sem autorização. Render gratuito pode suspender após inatividade e iniciar lentamente; 512MB foi referência de planejamento, validar plano real. Sem pings de keep-alive.

## Ambientes

Local: Docker PostgreSQL, Next dev, Spring Boot IDE; dados fictícios. Testing: Testcontainers e mocks externos; previews jamais usam DB produção. Prod: Vercel/Render/Neon, TLS, logs sanitizados. OAuth local/prod com callbacks separados; nenhuma credencial real em exemplos.

## Configuração prevista

Backend multi-stage Temurin 25-jdk → 25-jre, Maven Wrapper, non-root, PORT 8080 default, `JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=50.0 -XX:+ExitOnOutOfMemoryError`. Validar image tags, artefato único, user creation e heap/native memory. Tomcat max 20 threads/min spare 2; Hikari max5/min idle0/timeout10000ms; ddl-auto validate; open-in-view false; Flyway. Esses parâmetros são baseline, não medidos. PostgreSQL 18 Docker volume `/var/lib/postgresql`, bind `127.0.0.1:5432:5432`, health `pg_isready`; credenciais locais fictícias. Usar JDBC SSL `verify-full` conforme provedor; migrator e app separados. Configurar Neon com versão principal compatível; pool pequeno, conexão direta para migrações/backup conforme necessidade.

## Jobs externos

Spring Scheduler quando ativo + GitHub Actions agendado para disparar trabalho real (recorrências, FX, alertas, resumo). Jobs persistentes: tipo, horário, status, attempts, next_attempt_at, lease_until, idempotency_key, erro sanitizado. Startup recupera pendentes sem bloquear dashboard. Claim atômico, lease expirada recuperável, retry com backoff e limite, falha terminal visível. Eventos duráveis via Modulith/outbox. Agendamento externo pode atrasar; respeitar silêncio, evitar spam de avisos vencidos. Endpoint interno com secret e escopo mínimo; testar timeout/cold start, retry idempotente. Não presumir entrega pontual. Backups independentes do Render.

## E-mail

Decisão final: Gmail pessoal, não conta dedicada. SMTP pode ser bloqueado pelo plano; preferir avaliar Gmail API HTTPS com OAuth e escopo de envio mínimo, respeitando condições de conta e expiração/consentimento. Não usar senha da conta. Senha de app somente se disponível e conexão viável; armazenar credencial segura. Resend sem domínio restrito a testes; não presumir envio produção. EmailProvider adapter, MockEmailProvider em dev/test, central interna como fallback e sinalização de falha. Validar recuperação de senha antes de ativar produção; não remover requisito de e-mail silenciosamente.

## Deploy e observabilidade

Workflows frontend/backend CI, security, api-contract, deploy-production, database-backup, backup-restore-test, scheduled-jobs. PR checks, concurrency deploy, build imutável, migrações expand/contract, backup antes de alterações críticas. Smoke tests health, login permitido, consulta autenticada usando fixture segura, sem escrever dados reais. Rollback app para imagem/commit anterior somente schema compatível; recuperação de DB exige autorização. Actuator liveness/readiness, saúde pública mínima; Micrometer, logs traceId, memória heap/native, conexões, p95, jobs atrasados e último backup. Não provisionar Prometheus/Grafana/ELK inicialmente. Configurar alertas de falha operacional. GitHub Actions agendados podem atrasar/desabilitar; validar disponibilidade de proteções e CodeQL em repositório privado. Revisar custos e franquias mensalmente.

## Runbooks

Cold start: mostrar status, retry com backoff; escrita somente com idempotência. OOM: verificar métricas, reduzir concorrência/PDF e heap, validar limite; se inviável, registrar necessidade de mudança de hospedagem. FX indisponível: última taxa datada ou manual, jamais inventar. E-mail falha: retry limitado, central interna. Falha de backup: alertar, verificar credencial/espaço e repetir; não excluir último válido. Incidente de segredo: revogar/rotacionar, revisar logs e histórico, avaliar dados afetados. Restore em ambiente isolado primeiro.
