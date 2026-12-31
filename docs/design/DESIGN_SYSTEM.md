# Design system — referência pendente

A identidade visual deve derivar do protótipo existente do proprietário: https://claude.ai/artifact/SYFUp1AK3JNmWDMWKfYJox#page-dcb81aee8d83. O conteúdo não foi inspecionado neste planejamento; não inventar paleta, tipografia, logotipo ou layout definitivo. Nome Financial Dashboard é provisório. Solicitar código ou capturas antes de finalizar a direção visual. A Foundation pode construir estrutura neutra sem comprometer a identidade.

## Diretrizes aprovadas

PT-BR, preparado para i18n; Dark/Light/System; sidebar recolhível desktop e navegação adaptada mobile; dashboard inicial configurável; modal/drawer para operações rápidas, página para complexas; command palette, atalhos, pesquisa global. Dashboard widgets reorganizáveis/ocultáveis e preferências persistidas, filtros período/conta, modo privacidade e comparações. Tabelas: agrupamento por data, filtros, ordenação, paginação, seleção de colunas, edição/exclusão em massa com confirmação.

## Componentes

Usar Tailwind/shadcn/Radix/Lucide; tokens semânticos CSS `background`, `foreground`, `surface`, `border`, `primary`, `muted`, `success`, `warning`, `danger`, `chart-*`; definir valores após protótipo. Componentes: AppShell, Sidebar, Header, MobileNav, PageHeader, CurrencyInput (decimal string), MoneyDisplay, PrivacyMask, DateRangePicker, AccountSelect, CategoryPicker, StatusBadge (estado financeiro e temporal independentes), MetricCard, ChartCard, DataTable, EmptyState, ErrorState, Skeleton, ConfirmDialog, Drawer, NotificationCenter, CommandPalette. Não usar cor como único sinal; contraste WCAG 2.2 AA objetivo, foco visível, teclado, labels e mensagens acessíveis; gráficos com alternativa textual.

## Responsividade e estados

360/390/768/1366/1920/2560 px; adaptar tabelas em cards/scroll controlado, formulários e modais. Todas as funções mobile, operações complexas adaptadas. Loading/skeleton, vazio, erro, sucesso, sem conexão e sessão expirada em todas as telas. Cold start explícito com retry seguro; não duplicar operações. Privacidade oculta valores nos widgets/tabelas/tooltips; é recurso visual, não autorização. PWA instala via navegador; dados financeiros nunca cacheados no SW. Login e páginas privadas sem cache.

## Páginas propostas

/dashboard, /transactions, /accounts, /cards, /investments, /recurrences, /budgets, /goals, /emergency-fund, /debts, /calendar, /forecast, /reports, /import, /notifications, /settings. Categorias e lixeira podem ser abas/rotas auxiliares; login e recuperação independentes. A navegação definitiva seguirá o protótipo e testes de uso, sem eliminar funcionalidades aprovadas.
