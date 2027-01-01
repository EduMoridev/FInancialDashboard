# Segurança e privacidade

Política de implementação; controles ainda não verificados. STRIDE e OWASP Top 10/API Security como baseline. Riscos principais: credenciais vazadas, sessão comprometida, perda de dados, duplicidade financeira, edição inconsistente, indisponibilidade gratuita, publicação acidental de dados. 2FA adiado por decisão do proprietário; não desabilitar proteção Google da conta pessoal.

## Identidade

Cadastro público fechado, bootstrap autorizado por allowlist; login e-mail/senha e Google OIDC. Associar subject/provider somente com e-mail verificado e prova de identidade/reautenticação; não vincular automaticamente por e-mail não verificado. Argon2id (mínimo 12 caracteres, parâmetros calibrados em 512 MB, dependência crypto validada); reset token aleatório hash, 15 min, uso único, respostas genéricas e revogar sessões quando apropriado. Sessão Spring Session JDBC, rotação após login, idle 30min configurável, máximo absoluto 24h, listar/revogar sessões e logout. Cookie `__Host-session`, Path=/, HttpOnly, Secure, SameSite=Lax, sem Domain; local dev configuração distinta. CSRF em mutações; OAuth state/nonce, URL de callback canônica e redirects allowlisted. Sem tokens em localStorage. Reautenticação recente para exportar dados, senha, vínculo Google, encerrar sessões; confirmação para exclusão/restauração em massa. Recuperação sem e-mail funcional precisa de procedimento administrativo seguro antes de release.

## Autorização e dados

Extrair userId da sessão, consultas por `(id,userId)`, FKs compostas ou garantia equivalente. Testar dois usuários mesmo com acesso real único; ocultar recursos de terceiros (404/403 conforme contrato). Não confiar em frontend. Role migrator separada da app; backup leitura; admin restrito. Ledger append-only, reversões compensatórias. TLS verificado browser→Vercel→Render→Neon; sem criptografia de cada valor no banco nesta fase (provedores/admin fazem parte da confiança). Backups age; private key offline, tokens hash quando possível. Nenhum segredo ou CSV real em Git/logs/fixtures; auditoria sanitizada sem senhas/tokens; não registrar bodies financeiros. HTTPS, CSP compatível Next, HSTS, nosniff, frame-ancestors none/X-Frame-Options DENY, Referrer-Policy strict-origin-when-cross-origin, Permissions-Policy restritiva e Cache-Control no-store. Swagger e Actuator detalhado privados/desativados; health mínimo público.

## Proxy

Navegador acessa somente origem Vercel; proxy backend HTTPS preserva cookies e headers necessários, restringe destinos e métodos, não aceita URL arbitrária, filtra headers encaminhados não confiáveis; Spring usa configuração canônica de origem e redirects. Validar CSRF mesmo com proxy; CORS restritivo; Render público não é barreira de segurança, API exige sessão/credencial própria. Sem cache de respostas privadas. Testar OAuth/login/logout/cookies/cold start e limites de proxy.

## Limites iniciais

Login 5 falhas/15min (conta + origem, evitar lockout abusivo), reset 3/h, leituras 120/min, escritas 60/min, CSV 5/min, PDF 5/min, exportação 3/h. Persistir limites críticos. Upload 2MB e 10k linhas, paginação 25/máx100, título 150, descrição 2000, parcelas convencionais até120, empréstimo até600 meses, previsão até365 dias. Validar tamanho real, MIME/estrutura, encoding e parsing; mitigar CSV injection se houver exportação tabular futura; evitar regex DoS. PDF usa templates confiáveis e não carrega URLs arbitrárias; limitar processamento. Rate limits/metas são parâmetros iniciais a medir.

## Segredos e publicação

Render env: DATABASE_URL/USERNAME/PASSWORD, GOOGLE_CLIENT_ID/SECRET, APP_PUBLIC_URL, APP_ALLOWED_EMAIL, APP_INITIAL_PASSWORD (temporária: cria a conta ou redefine a senha e deve ser removida em seguida), GMAIL_REFRESH_TOKEN (escopo `gmail.send`), INTERNAL_JOB_SECRET. Vercel: BACKEND_URL e variáveis públicas não secretas; nunca segredo NEXT_PUBLIC_. GitHub Secrets: deploy e backup, credencial restrita R2. Gitleaks e revisão de todo histórico antes de publicar; rotacionar qualquer segredo exposto, mesmo se removido. Dependabot, Trivy, CodeQL se disponível no plano, revisão de CVEs. Não compartilhar relatórios reais em demonstração.

## PWA e operação

Cache somente estáticos públicos e offline genérico, sem respostas financeiras, PDF ou extratos. TanStack Query limpa cache em logout; revalidar sessão após background. Alertas por e-mail sem valores sensíveis por padrão. Jobs externos usam secret rotacionável e escopo estreito, deduplicação/lease; não usar pings artificiais. Backup e restore testados; nunca restaurar produção sem autorização explícita. Logs estruturados com traceId/duração/status, sem payload sensível. Threat modeling e testes revisados por release.

## Divulgação de vulnerabilidades

Não publicar detalhes de dados pessoais ou credenciais em Issues públicas. Canal privado a definir antes de tornar repo público. Segurança crítica bloqueia release. Ver [testes](docs/testing/TESTING.md) e [pendências](docs/product/OPEN_ITEMS.md).
