# TDD — Desenvolvimento guiado por testes

Este documento mostra **como** os testes guiaram o código do projeto (Módulo 13 / aula de testes)
e onde estão os relatórios de cobertura exigidos (**acima de 85%** no backend e no frontend).

## 1. O ciclo usado: vermelho → verde → refatorar

```mermaid
flowchart LR
  S[Cenário da spec<br/>docs/sdd] --> R[1. VERMELHO<br/>escreve o teste e vê falhar]
  R --> G[2. VERDE<br/>código mínimo para passar]
  G --> F[3. REFATORAR<br/>melhora sem quebrar]
  F --> R
```

1. **Vermelho:** antes do código, escreve-se um teste a partir de um cenário da especificação
   ([docs/sdd](../sdd/README.md)). O teste tem que **falhar**, o que prova que ele testa algo.
2. **Verde:** escreve-se o mínimo de código para o teste passar.
3. **Refatorar:** melhora-se o código (nomes, duplicação, formatação Spotless) com todos os
   testes verdes como rede de segurança.

## 2. Exemplos reais do projeto

### 2.1 Preço médio (`CalculadoraPosicaoTest`, backend)

Spec: [carteira-e-preco-medio.md](../sdd/carteira-e-preco-medio.md) · Decisão: [ADR-0003](../adr/0003-preco-medio-ponderado-com-custos.md)

| Teste (vermelho) | O que ele exige | Código que o deixa verde |
|------------------|-----------------|--------------------------|
| `precoMedioIncluiOsCustosDaCompra` | 100 @ R$ 10 + 100 @ R$ 12, com R$ 5 de custos em cada → **R$ 11,05**. Um cálculo que ignorasse os custos daria R$ 11,00 e o teste falharia. | `CalculadoraPosicao` soma corretagem, impostos e outros custos ao custo em carteira. |
| `vendaRealizaLucroSemMudarOPrecoMedio` | Venda de 4 @ R$ 25 com R$ 2 de custos → lucro **R$ 18** e preço médio **continua R$ 20**. | A venda baixa `qtd × preço médio` do custo, sem recalcular o preço médio. |
| `vendaTotalZeraOCustoEmCarteira` | Depois da venda total o custo é **exatamente zero**, sem resíduo de arredondamento. | Na venda total o custo restante é baixado inteiro (regra isolada no `Acumulador`). |

A classe não depende de Spring nem de banco: os 6 testes rodam em milissegundos, o que deixa o
ciclo TDD rápido.

### 2.2 URL de admin colada pelo investidor (`guards.spec.ts`, frontend)

Spec: [controle-de-acesso.md](../sdd/controle-de-acesso.md) · Decisão: [ADR-0002](../adr/0002-dupla-trava-de-autorizacao.md)

| Teste (vermelho) | O que ele exige | Código que o deixa verde |
|------------------|-----------------|--------------------------|
| "INVESTIDOR que cola a URL /admin/usuarios volta para /inicio com aviso" | Investidor nunca fica numa tela `/admin/**`. | `adminGuard` em `canActivate` **e** `canActivateChild` da rota `/admin`. |
| "o papel vale o que o SERVIDOR disser, mesmo com sessionStorage adulterado para ADMIN" | Um guard que confiasse no `sessionStorage` deixaria passar e o teste falharia. | O guard confirma o papel em `GET /api/auth/me` antes de liberar a rota. |
| "ADMIN em rota de investidor é levado ao painel admin" | Cada perfil volta para a sua própria área. | **Refatoração:** a regra comum virou `areaGuard(papel)`, usada por `adminGuard` e `investidorGuard`. |

### 2.3 Bug encontrado por um teste vermelho (08/12/2026)

Ao subir a cobertura de ramos para 85%, foi escrito
`RegistroCvmFacadeTest` com um CSV da CVM **igual ao real**, que começa com BOM (marca de byte
UTF-8). O teste **falhou**: o cabeçalho `CNPJ_CIA` vinha como `ï»¿CNPJ_CIA` e a corretora
não era encontrada. Ou seja, o teste achou um **bug de verdade** que nenhum teste anterior pegava.

- Correção: `RegistroCvmFacade.semBom(...)` remove o BOM antes de ler o cabeçalho.
- O teste ficou verde e permanece como proteção contra regressão.

## 3. Pirâmide de testes

```
              ┌──────────────┐
              │  E2E / carga │  k6 (carga) e OWASP ZAP (segurança) no CI
            ┌─┴──────────────┴─┐
            │    Integração    │  *IntegrationTest / *IT: Spring + H2 + WireMock
          ┌─┴──────────────────┴─┐
          │      Unitários       │  JUnit 5 + Mockito (back) · Vitest (front)
          └──────────────────────┘
```

| Camada | Ferramentas | Exemplos |
|--------|-------------|----------|
| Unitário (back) | JUnit 5, AssertJ, Mockito | `CalculadoraPosicaoTest`, `ProvedoresDeCotacaoTest`, `RegistroCvmFacadeTest` |
| Integração (back) | Spring Boot Test, MockMvc, H2, WireMock | `CarteiraOperacaoIntegrationTest`, `SegurancaIntegrationTest`, `AcaoIntegrationTest` |
| Unitário/componente (front) | Vitest, Angular TestBed | `guards.spec.ts`, specs dos serviços e telas |

## 4. Portões de qualidade (85%)

A cobertura mínima é **imposta pelo build**: abaixo dela o build falha, localmente e no CI.

| Onde | Configuração | Mínimo |
|------|--------------|--------|
| Backend | `backend/pom.xml` → JaCoCo `jacoco.min.line` / `jacoco.min.branch` | **85% linhas e 85% ramos** |
| Frontend | `frontend/angular.json` → `coverageThresholds` | **85% statements, lines, functions e branches** |

### Números atuais (08/12/2026)

| Projeto | Testes | Linhas | Ramos | Outras |
|---------|--------|--------|-------|--------|
| Backend | **142** (140 unitários + 2 IT) | **97,7%** | **89,1%** | instruções 97,8% · métodos 96,7% |
| Frontend | **78** | **98,1%** | **87,3%** | statements 95,9% · functions 89,0% |

## 5. Como rodar e abrir os relatórios

**Backend** (na pasta `backend`):

```powershell
.\mvnw.cmd verify
```

Relatório: `backend/target/site/jacoco/index.html` (abrir no navegador).

**Frontend** (na pasta `frontend`):

```powershell
npm run test:coverage
```

Relatório: `frontend/coverage/frontend/index.html` (abrir no navegador).

No GitHub, os dois relatórios são publicados como **artefatos** de cada execução do workflow
de CI (aba *Actions* → execução do **CI** → *Artifacts* → `jacoco-backend` e `cobertura-frontend`).
