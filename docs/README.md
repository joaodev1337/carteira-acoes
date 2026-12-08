# Documentação do projeto — Vértice Invest

Projeto de **João Augusto** · Desenvolvimento Assistido por IA.

Cada documento responde a uma pergunta diferente. Eles se encadeiam assim:
o **PRD** diz *o que* construir e *para quem*; a **RFC** propõe *como*; cada decisão
técnica importante vira um **ADR**; as **specs (SDD)** descrevem o comportamento em
cenários verificáveis; e o **TDD** mostra como cada cenário virou teste antes do código.

```mermaid
flowchart LR
  PRD["PRD<br/>o quê e para quem"] --> RFC["RFC<br/>proposta técnica"]
  RFC --> ADR["ADRs<br/>decisões e motivos"]
  PRD --> SDD["Specs (SDD)<br/>cenários Dado/Quando/Então"]
  SDD --> TDD["TDD<br/>teste vermelho → código → refatora"]
  TDD --> COB["Relatórios<br/>JaCoCo + Vitest ≥ 85%"]
```

| Documento | Pergunta que responde | Arquivo |
|-----------|----------------------|---------|
| **PRD** — Product Requirements Document | O que o produto faz, para quem e como saber se deu certo? | [prd/PRD-001-carteira-de-acoes.md](prd/PRD-001-carteira-de-acoes.md) |
| **RFC** — Request for Comments | Qual a arquitetura proposta e quais alternativas foram descartadas? | [rfc/RFC-001-arquitetura-da-plataforma.md](rfc/RFC-001-arquitetura-da-plataforma.md) |
| **ADR** — Architecture Decision Records | Por que cada decisão técnica foi tomada? | [adr/](adr/README.md) (10 decisões) |
| **SDD** — Spec-Driven Development | Qual o comportamento esperado, cenário por cenário? | [sdd/](sdd/README.md) (3 especificações) |
| **TDD** — Test-Driven Development | Como os testes guiaram o código e como medir a cobertura? | [tdd/TDD.md](tdd/TDD.md) |
| Grafo do código (**Graphify**) | Como as partes do sistema se ligam? | [../graphify-out/](../graphify-out/GRAPH_REPORT.md) |
| Segurança (Módulo 11) | Quais ameaças e como cada achado foi tratado? | [../security/stride.md](../security/stride.md), [../security/triagem.md](../security/triagem.md) |
| Desempenho (Módulo 13) | O sistema aguenta carga dentro do SLO? | [desempenho.md](desempenho.md) |

## Relação com os módulos da disciplina

| Módulo | Onde aparece |
|--------|--------------|
| 3 — TDD e cobertura | `tdd/TDD.md`, portões de 85% no `pom.xml` e no `angular.json` |
| 5 — Design e revisão | `rfc/`, `adr/` (alternativas comparadas, *Design It Twice*) |
| 6 — Padrões de projeto | ADR-0004 (Strategy nos provedores), ADR-0006 (Facade nas integrações) |
| 7/8 — OpenSpec / Spec Kit (SDD) | `sdd/` com `### Requirement` e `#### Scenario` |
| 9 — Context engineering | `AGENTS.md` aponta para cá em vez de repetir o conteúdo |
| 11, 12, 13 | `security/`, `.github/workflows/`, `perf/` e `observability/` |
