# AGENTS.md — instruções para agentes de IA neste repositório

Projeto **Vértice Invest** (carteira de ações B3 + EUA), criado por **João Augusto**.

## Estrutura
- `backend/` — Spring Boot 3.5 (Java 17+), Maven. Pacote `br.com.vertice.carteira`.
- `frontend/` — Angular 22 standalone + Angular Material + ApexCharts, testes Vitest.
- `scripts/` — gate de segurança, executor de agente, digest de observabilidade.
- `security/`, `semgrep-rules/` — Módulo 11. `.agents/prompts/` — prompts do CI (Módulo 12).
- `perf/`, `observability/` — Módulo 13.
- `docs/` — PRD, RFC, ADRs, especificações SDD (cada cenário aponta para um teste) e TDD.
  Antes de mudar uma regra, leia a spec em `docs/sdd/` e o ADR correspondente.
- `graphify-out/` — grafo do código (Graphify). Para entender dependências, leia
  `graphify-out/GRAPH_REPORT.md` antes de varrer arquivos; regenere com `graphify update .`.

## Comandos
- Backend: `cd backend && ./mvnw verify` (testes + JaCoCo gate 85% linhas / 85% ramos)
- Segurança do bytecode: `cd backend && ./mvnw compile spotbugs:check`
- Frontend: `cd frontend && npm run test:coverage` (Vitest + v8, gate 85% statements/linhas/funções/ramos)
- Gate de segurança completo: `./scripts/security_gate.sh`
- Carga: `docker run --rm -i --network host grafana/k6:2.3.0 run - < perf/carteira.js`

## Regras do projeto
- Controllers devolvem **DTOs** (`record ...Response`), nunca entidades JPA.
- Toda rota `/api/admin/**`, `/api/usuarios/**` e escrita de ações/corretoras exige `ADMIN`.
- No Angular, rotas de admin ficam sob `/admin` com `adminGuard` (canActivate + canActivateChild);
  investidor que acessar uma URL de admin volta para `/inicio`.
- Dinheiro é `BigDecimal` (backend) e sempre exibido com o pipe `dinheiro` (frontend).
- Erros seguem ProblemDetail com `codigo` estável (ex.: `TICKER_DUPLICADO`).
- Nada de segredo no código: produção usa variáveis de ambiente (`.env.example`).

## Ao terminar
Rode `./mvnw verify` e `npm run test:coverage`; se mexeu em segurança, rode
`./scripts/security_gate.sh` e registre falsos positivos em `security/triagem.md`.
