# ADR-019 — Testes de propriedades sem jqwik

**Status:** aprovado pelo proprietário em 2026-12-31. Substitui apenas o jqwik previsto em TECH_STACK e TESTING; os testes de propriedades continuam obrigatórios.

## Contexto
O jqwik 1.10.2 é construído para o JUnit Platform 1.x, e o projeto usa a 6.1, definida pelo Spring Boot. A partir da 1.10, os [mantenedores](https://jqwik.net/release-notes.html) declaram que ele não deve ser usado por agentes de IA, que escrevem parte deste código (consultado em 2026-12-31).

## Alternativas consideradas
jqwik 1.9.3, sem essa restrição, mas presa ao JUnit Platform 1.13; rebaixar o JUnit e sair do BOM do Spring Boot.

## Decisão
Escrever as propriedades em JUnit puro: um laço com `java.util.Random` de semente fixa, que gera os casos e verifica a regra em cada um.

## Consequências
Nenhuma dependência nova, e toda falha se repete igual. Não há redução automática do caso que falhou nem casos de borda gerados: limites conhecidos precisam de testes próprios.

## Revisão
Alterações materiais exigem novo ADR com justificativa, testes e aprovação do proprietário. Não reescrever histórico da decisão.
