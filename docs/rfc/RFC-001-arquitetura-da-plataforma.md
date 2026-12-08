# RFC-001 — Arquitetura da plataforma Vértice Invest

| Campo | Valor |
|-------|-------|
| Autor | João Augusto |
| Status | **Aceita** (implementada) |
| Data | 07/12/2026 |
| Responde ao | [PRD-001](../prd/PRD-001-carteira-de-acoes.md) |

## 1. Resumo

Propõe uma aplicação web em duas partes: uma **API REST em Spring Boot** que concentra as
regras financeiras, a segurança e as integrações externas, e um **SPA em Angular** que só
apresenta dados. O frontend nunca decide sozinho sobre permissões nem sobre valores.

## 2. Motivação

O PRD exige cálculo financeiro confiável, separação rígida entre investidor e administrador e
cotações reais. Colocar essas regras no servidor garante que valem para qualquer cliente
(navegador, Swagger, `curl`) e que podem ser testadas de forma isolada.

## 3. Proposta

```mermaid
flowchart LR
  subgraph Navegador
    SPA["Angular 22<br/>guards + interceptor JWT"]
  end
  subgraph API["Spring Boot 3.5 (porta 8085)"]
    SEC["Spring Security<br/>JWT + papel do banco"]
    REG["Regras de negócio<br/>CalculadoraPosicao"]
    INT["Integrações (OpenFeign)<br/>fachadas + fallback"]
  end
  DB[("H2 (dev) / PostgreSQL (prod)<br/>Flyway")]
  EXT["Brapi · Twelve Data · PTAX/BCB<br/>BrasilAPI · CNPJ.ws · CVM"]
  SPA -- "HTTPS /api + Bearer" --> SEC --> REG --> DB
  REG --> INT --> EXT
```

### 3.1 Backend

- **Pacotes por domínio** (`auth`, `usuario`, `carteira`, `operacao`, `acao`, `cotacao`,
  `corretora`, `integracao`, `security`, `observability`), não por camada técnica.
- Controllers devolvem **DTOs** (`record ...Response`); entidades JPA nunca saem da API
  (regra verificada por uma regra Semgrep própria).
- Erros no formato **ProblemDetail (RFC 9457)** com `codigo` estável ([ADR-0007](../adr/0007-dinheiro-em-bigdecimal-e-erros-problemdetail.md)).
- Esquema versionado pelo **Flyway** ([ADR-0008](../adr/0008-flyway-com-h2-no-dev-e-postgresql-em-producao.md)).

### 3.2 Frontend

- Componentes **standalone** com **signals**, sem zone.js ([ADR-0010](../adr/0010-angular-standalone-signals-e-vitest.md)).
- Duas áreas com layouts diferentes: investidor (verde) e administrador (âmbar).
- `adminGuard` e `investidorGuard` confirmam o papel em `GET /api/auth/me` ([ADR-0002](../adr/0002-dupla-trava-de-autorizacao.md)).

### 3.3 Integrações externas

| Serviço | Uso | Reserva se falhar |
|---------|-----|-------------------|
| Brapi | Cotação B3 | Simulador (só tickers conhecidos, marcado `SIMULADO`) |
| Twelve Data | Cotação EUA | Simulador |
| PTAX / BCB | Dólar oficial | Taxa de reserva configurável |
| BrasilAPI CNPJ | Dados cadastrais | CNPJ.ws + complemento pelo CEP |
| BrasilAPI CVM | Registro da corretora | ZIP de dados abertos da CVM |

## 4. Alternativas consideradas

| Alternativa | Por que foi descartada |
|-------------|------------------------|
| Sessão em servidor (cookie + `HttpSession`) | Exige estado no servidor e proteção CSRF; o JWT stateless com papel conferido no banco atende melhor ([ADR-0001](../adr/0001-jwt-stateless-com-papel-conferido-no-banco.md)) |
| Confiar no papel gravado dentro do JWT | Um token antigo continuaria "admin" depois de rebaixado; consultar o banco revoga na hora |
| Calcular preço médio no frontend | Duplicaria a regra e permitiria valores divergentes; o servidor é a fonte única |
| `double` para dinheiro | Erros de arredondamento binário (0,1 + 0,2 ≠ 0,3) |
| Um único provedor de cotação | Ponto único de falha; a interface `ProvedorCotacao` permite somar fontes ([ADR-0004](../adr/0004-provedores-de-cotacao-com-fallback-e-simulador.md)) |
| Jest/Karma no frontend | O Angular 22 adota o Vitest no builder oficial; coverage-v8 sem instrumentação extra |

## 5. Segurança

Modelo de ameaças em [STRIDE](../../security/stride.md). Pontos centrais: JWT HS256 com segredo
≥ 32 bytes obrigatório em produção, BCrypt, limite de 5 tentativas de login em 5 minutos,
campos desconhecidos recusados no JSON (evita `"papel":"ADMIN"` no cadastro), CSP no nginx.

## 6. Plano de testes

TDD com pirâmide: unitários para regras puras (`CalculadoraPosicao`, fachadas), integração com
MockMvc para fluxos e segurança, testes de componente no Angular e verificação de
acessibilidade. Portão de **85% de linhas e ramos** nos dois lados. Detalhes em [TDD.md](../tdd/TDD.md).

## 7. Questões em aberto

- Tokens pagos das APIs de cotação para cobrir todos os tickers sem simulador.
- Migração para Spring Boot 4 (Spring 7) quando as dependências estiverem estáveis; três
  vulnerabilidades do Spring 6.2 sem correção estão triadas em `security/triagem.md` (T-08 a T-10).
