# Design system

A identidade visual deriva do protótipo do proprietário, "Dashboard Financeiro — Paleta e Wireframe": https://claude.ai/artifact/SYFUp1AK3JNmWDMWKfYJox. Lido em 2026-12-31. Referência proposta para as telas: o quadro "UI glass — Visão geral", a confirmar pelo proprietário. Nome Financial Dashboard é provisório; o protótipo usa "Finanças". Não inventar logotipo nem paleta fora dele.

## Identidade do protótipo (tema escuro)

| Token | Valor | Uso |
|---|---|---|
| `background` | #111217 | Página |
| `surface` | #181A21 | Cards e painéis |
| `surface-2` | #20232C | Item ativo, hover, menus |
| `border` | #2C303B | Divisórias e trilhos |
| `control` | #667285 | Borda de campos e botões; `border` não chega aos 3:1 exigidos. No protótipo é o neutro de dados |
| `foreground` | #FFFFFF | Texto principal |
| `muted` | #A7B0BC | Rótulos e texto secundário |
| `subtle` | #8791A0 | Legendas e ajuda |
| `primary` | #DFE5EB, com texto #111217 | Botões, ícones, seleção |
| `accent` | #6EA8FE | Dados, links, série principal |
| `success` | #6FDDB4 | Receitas, variação favorável |
| `danger` | #F4775A | Despesas, limite estourado |
| `warning` | #EBBB54 | Perto do limite |
| `chart-1` a `chart-5` | #CFE1FF, #9CC3FE, #6EA8FE, #4A7FD1, #3F68B0 | Gráficos com várias séries |

Títulos e valores em Space Grotesk; texto em Inter, com algarismos tabulares. Painéis translúcidos com desfoque e cantos de 17 a 27 px, ícones de traço e navegação em pílula no rodapé.

**Aplicado em 2027-01-01** a todas as telas. As cores usadas ficam em `apps/web/src/app/globals.css` e os estilos de botão, campo, link e painel em `components/ui/classes.ts`; as demais da tabela entram com a tela que as usar. As fontes são baixadas no build e servidas pelo próprio site. Duas diferenças do protótipo, por contraste e desempenho: o painel usa `surface` a 85% em vez de vidro a 7%, e o brilho do fundo é um degradê sem desfoque. Menor contraste medido: 6,2:1 em texto e 3,5:1 em borda de campo.

**Ainda sem definição:** o protótipo só tem tema escuro e a tela Visão geral. Tema claro e demais telas precisam de aprovação. A navegação em pílula diverge da sidebar descrita abaixo; qual das duas vale também depende dele. Até lá, os links ficam no topo.

## Diretrizes aprovadas

PT-BR, preparado para i18n; Dark/Light/System; sidebar recolhível desktop e navegação adaptada mobile; dashboard inicial configurável; modal/drawer para operações rápidas, página para complexas; command palette, atalhos, pesquisa global. Dashboard widgets reorganizáveis/ocultáveis e preferências persistidas, filtros período/conta, modo privacidade e comparações. Tabelas: agrupamento por data, filtros, ordenação, paginação, seleção de colunas, edição/exclusão em massa com confirmação.

## Componentes

Usar Tailwind/shadcn/Radix/Lucide; tokens semânticos CSS `background`, `foreground`, `surface`, `border`, `primary`, `muted`, `success`, `warning`, `danger`, `chart-*`; definir valores após protótipo. Componentes: AppShell, Sidebar, Header, MobileNav, PageHeader, CurrencyInput (decimal string), MoneyDisplay, PrivacyMask, DateRangePicker, AccountSelect, CategoryPicker, StatusBadge (estado financeiro e temporal independentes), MetricCard, ChartCard, DataTable, EmptyState, ErrorState, Skeleton, ConfirmDialog, Drawer, NotificationCenter, CommandPalette. Não usar cor como único sinal; contraste WCAG 2.2 AA objetivo, foco visível, teclado, labels e mensagens acessíveis; gráficos com alternativa textual.

## Responsividade e estados

360/390/768/1366/1920/2560 px; adaptar tabelas em cards/scroll controlado, formulários e modais. Todas as funções mobile, operações complexas adaptadas. Loading/skeleton, vazio, erro, sucesso, sem conexão e sessão expirada em todas as telas. Cold start explícito com retry seguro; não duplicar operações. Privacidade oculta valores nos widgets/tabelas/tooltips; é recurso visual, não autorização. PWA instala via navegador; dados financeiros nunca cacheados no SW. Login e páginas privadas sem cache.

## Páginas propostas

/dashboard, /transactions, /accounts, /cards, /investments, /recurrences, /budgets, /goals, /emergency-fund, /debts, /calendar, /forecast, /reports, /import, /notifications, /settings. Categorias e lixeira podem ser abas/rotas auxiliares; login e recuperação independentes. A navegação definitiva seguirá o protótipo e testes de uso, sem eliminar funcionalidades aprovadas.
