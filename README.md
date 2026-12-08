# Vértice Invest — Carteira de Ações

Aplicação web para acompanhar carteiras de ações da **B3** e dos **EUA**: compras, vendas,
preço médio ponderado, lucro realizado e não realizado, tudo consolidado em reais pela
**PTAX do Banco Central**. Possui área do **investidor** e área **administrativa** separadas.

**Autor:** João Augusto · Disciplina de Desenvolvimento Assistido por IA (módulos 11, 12 e 13).

| Camada | Tecnologias |
|--------|-------------|
| Backend | Java 17+, Spring Boot 3.5 (Web, Data JPA, Validation, Security, OAuth2 Resource Server/JWT, Cache), OpenFeign, Flyway, PostgreSQL/H2, springdoc-openapi, Lombok, Caffeine |
| Frontend | Angular 22 (standalone + signals), Angular Material/CDK, ApexCharts (ng-apexcharts), material-icons |
| Testes | JUnit 5 + MockMvc + Mockito, **JaCoCo**; Vitest + jsdom + **@vitest/coverage-v8**, axe-core |
| Qualidade/Segurança | Spotless, Prettier, SpotBugs + Find Security Bugs, Semgrep, gitleaks, CycloneDX + OSV-Scanner, OWASP ZAP |
| Observabilidade | Actuator, Micrometer/Prometheus, OpenTelemetry (OTLP), logs ECS, k6, Grafana otel-lgtm |

## APIs externas usadas

| Serviço | Para quê | Observação |
|---------|----------|------------|
| [Brapi](https://brapi.dev) | Cotação de ações da B3 | Sem token: só PETR4, MGLU3, VALE3, ITUB4 (`BRAPI_TOKEN` libera todas) |
| [Twelve Data](https://twelvedata.com) | Cotação de ações dos EUA | Chave `demo` só responde AAPL (`TWELVE_DATA_API_KEY`) |
| [PTAX/BCB (Olinda)](https://olinda.bcb.gov.br) | Dólar oficial (venda) | Sem chave |
| [BrasilAPI](https://brasilapi.com.br) | CNPJ, CEP e corretoras na CVM | Sem chave |
| [CNPJ.ws](https://publica.cnpj.ws) | Contingência de CNPJ | Sem chave |
| [Dados abertos CVM](https://dados.cvm.gov.br) | Contingência do cadastro de intermediários | Sem chave |

Se um provedor de cotação cair (ou exigir chave), um **simulador determinístico** cobre apenas
os tickers conhecidos e marca a fonte como `SIMULADO` — nunca inventa preço para ticker inexistente.

## Como rodar (desenvolvimento)

Pré-requisitos: **Java 17+**, **Node 22+** (testado no 24). Portas: API **8085**, frontend **4200**.

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

```powershell
cd frontend
npm install
npm start
```

Abra http://localhost:4200. O perfil `dev` usa H2 em arquivo e cria dados de demonstração:

| Perfil | E-mail | Senha |
|--------|--------|-------|
| Investidor | `investidor@vertice.local` | `Investidor@2026` |
| Administrador | `admin@vertice.local` | `Admin@2026` |

Documentação da API: http://localhost:8085/swagger-ui/index.html

## Testes e relatórios de cobertura

```powershell
cd backend
.\mvnw.cmd verify
start target\site\jacoco\index.html
```

```powershell
cd frontend
npm run test:coverage
start coverage\frontend\index.html
```

| Relatório | Gate mínimo | Resultado atual |
|-----------|-------------|-----------------|
| JaCoCo (backend, 104 testes) | 80% linhas / 70% ramos | **95,6% linhas / 78,1% ramos** |
| Vitest v8 (frontend, 78 testes) | 85% linhas / 75% ramos | **98,1% linhas / 87,3% ramos** |

## Segurança: área de admin × investidor

- **Backend**: `/api/usuarios/**`, `/api/admin/**` e escrita de ações/corretoras exigem papel
  `ADMIN` (403 para investidor). O papel vem do banco a cada requisição, não do token adulterável.
- **Frontend**: rotas `/admin/**` têm `adminGuard` (canActivate + canActivateChild), que confirma
  o papel em `/api/auth/me`. Um investidor que cola a URL de uma tela de admin é **devolvido para
  `/inicio`** com o aviso "Área restrita ao administrador". Sem login → `/login?returnUrl=...`.
- Testes que provam: `frontend/src/app/core/guards.spec.ts` e `SegurancaIntegrationTest`.

Mais detalhes: [modelo de ameaças STRIDE](security/stride.md) · [triagem](security/triagem.md).

## Módulos da disciplina

| Módulo | Onde está |
|--------|-----------|
| **11 — Segurança** | `scripts/security_gate.sh`, `semgrep-rules/` (regra própria + teste), `.gitleaks.toml`, `backend/spotbugs-*.xml`, `security/` (STRIDE, triagem, regras ZAP), `.github/workflows/security.yml`, `.agents/prompts/triagem-seguranca.md` |
| **12 — Agentes no CI/CD** | `scripts/agent-run.sh` (somente leitura, `DRY_RUN`), `scripts/agent-install.sh` (versões fixas), `opencode.json`, `.agents/prompts/ci-*.md`, workflows `triagem`, `revisao-pr`, `notas-versao`, `workflows-lint` (zizmor + actionlint), `CODEOWNERS`, `CHANGELOG.md`, `AGENTS.md` |
| **13 — Desempenho e observabilidade** | Actuator/Prometheus/OTel/ECS no backend, `perf/carteira.js` (k6 com limiares), `observability/slo.json`, `scripts/obs_digest.py`, `.agents/prompts/obs-analise.md`, `.github/workflows/observabilidade.yml`, `docs/desempenho.md` |

## Docker (ambiente completo)

```powershell
copy .env.example .env
docker compose -f deploy/docker-compose.yml --env-file .env up -d --build
```

Aplicação em http://localhost:8088 (PostgreSQL + API em perfil `prod` + nginx).
Com `--profile observabilidade`, Grafana em http://localhost:3000.

---
Projeto desenvolvido por **João Augusto**.
