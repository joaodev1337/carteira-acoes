# ADR-0010 — Angular standalone com signals e testes com Vitest + coverage-v8

- **Status:** Aceito · 07/12/2026
- **Código:** `frontend/src/app/**`, `frontend/angular.json` (builder `@angular/build:unit-test`, `coverageThresholds`)

## Contexto

O frontend precisa ser simples de testar e de medir: o professor confere a porcentagem de
cobertura no relatório.

## Decisão

- Angular 22 com componentes **standalone**, estado em **signals** e detecção de mudanças
  sem zone.js; Angular Material para os componentes e ApexCharts para os gráficos.
- Testes com **Vitest** (executor oficial do builder do Angular 22) em **jsdom**, cobertura
  pelo **@vitest/coverage-v8** e verificação de acessibilidade com **axe-core**.
- Portão no `angular.json` (`coverageThresholds`): **85%** de linhas, comandos, funções e
  ramos. Se qualquer métrica cair abaixo, `npm run test:coverage` falha.

## Alternativas

| Alternativa | Motivo da recusa |
|-------------|------------------|
| Karma + Jasmine | Descontinuado pelo time do Angular |
| Jest | Exige configuração extra; o Vitest já vem integrado ao builder |
| NgModules + zone.js | Mais código cerimonial e detecção de mudança menos previsível |

## Consequências

- (+) `npm run test:coverage` gera o relatório HTML com a porcentagem por pasta e arquivo.
- (−) No jsdom o ApexCharts não desenha SVG; o componente de gráfico mostra uma versão em
  texto acessível nos testes.
