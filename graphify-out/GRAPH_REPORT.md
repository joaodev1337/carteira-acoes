# Graph Report - repo  (2026-12-08)

## Corpus Check
- 194 files · ~53,708 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 24 file(s) not represented in the graph (top: (none) 10, .scss 4, .toml 2)

## Summary
- 2154 nodes · 5685 edges · 128 communities (90 shown, 38 thin omitted)
- Extraction: 88% EXTRACTED · 12% INFERRED · 0% AMBIGUOUS · INFERRED: 690 edges (avg confidence: 0.86)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- org.springframework.web.bind.annotation.GetMapping
- org.junit.jupiter.api.Test
- Corretora
- with
- @angular/core
- environment
- Usuario
- RegistroCvmFacadeTest
- investidor.spec.ts
- RegrasSimplesTest.java
- ApiService
- org.springframework.transaction.annotation.Transactional
- publico.spec.ts
- spring
- with
- org.springframework.data.domain.Pageable
- app
- GlobalExceptionHandler.java
- SegurancaIntegrationTest
- SessaoService
- lombok.RequiredArgsConstructor
- app.routes.ts
- workflows-lint.yml
- Operacao
- .cnpj
- Acao
- V1__esquema_inicial.sql
- org.junit.jupiter.api.DisplayName
- MonitorIntegracoes
- ProvedoresDeCotacaoTest
- ADR-0003 — Preço médio ponderado com custos; venda não altera o preço médio
- OperacaoDtos.java
- CorretoraIntegrationTest
- .registrar
- ProvedoresDeCotacaoTest.java
- app
- rules
- ExemploController
- .historicoDaCarteira
- CorrelationIdFilter.java
- datasource
- steps
- integracoes
- CarteiraOperacaoIntegrationTest
- dependencies
- UsuariosAdminPagina
- with
- SecurityConfig
- UsuarioJwtConverter.java
- management
- RFC-001-arquitetura-da-plataforma.md
- devDependencies
- backend
- OperacaoResponse
- org.springframework.context.annotation.Bean
- AcoesAdminPagina
- notas-versao.yml
- observabilidade.yml
- security.yml
- steps
- IntegracaoBase
- doc 0
- RFC-001 — Arquitetura da plataforma Vértice Invest
- ci.yml
- triagem.yml
- obs_digest.py
- CarteiraApplication.java
- OpenApiConfig.java
- package.json
- with
- opencode.json
- LimitadorLogin
- default
- Requirement: Investidor não abre telas de administrador
- scripts
- CarteirasPagina
- Vértice Invest — Carteira de Ações
- LimitadoInputStream
- PRD-001 — Vértice Invest: carteira de ações B3 + EUA
- coverageThresholds
- frontend
- Frontend
- CorretorasAdminPagina
- steps
- digest
- angular.json
- build
- triagem
- AGENTS.md — instruções para agentes de IA neste repositório
- distribution
- server
- adr/README.md
- ADR-0010 — Angular standalone com signals e testes com Vitest + coverage-v8
- serve
- options
- AcoesPagina
- OperacoesPagina
- notas
- springdoc
- cotacoes
- health
- tracing
- [1.0.0] - 2026-12-08
- ADR-0002 — Dupla trava de autorização: guard no Angular + `ROLE_ADMIN` no backend
- ADR-0007 — Dinheiro em `BigDecimal` e erros em ProblemDetail com código estável
- ADR-0008 — Flyway com H2 no desenvolvimento e PostgreSQL em produção
- ADR-0009 — Atualização automática das cotações a cada 15 minutos
- TDD — Desenvolvimento guiado por testes
- development
- production
- PainelAdminPagina
- security_gate.sh
- on
- ci-notas.md
- ci-triagem.md
- obs-analise.md
- triagem-seguranca.md
- tslib@^2.3.0
- jsdom@^31.0.0
- prettier@^3.8.1
- formatos.ts
- br.com.vertice:carteira-acoes-api

## God Nodes (most connected - your core abstractions)
1. `ApiService` - 46 edges
2. `Operacao` - 41 edges
3. `Acao` - 40 edges
4. `IntegracaoBase` - 40 edges
5. `Usuario` - 39 edges
6. `@angular/core` - 37 edges
7. `Corretora` - 36 edges
8. `Carteira` - 33 edges
9. `Mercado` - 32 edges
10. `CarteiraService` - 30 edges

## Surprising Connections (you probably didn't know these)
- `4. Alternativas consideradas` --references--> `ProvedorCotacao`  [INFERRED]
  docs/rfc/RFC-001-arquitetura-da-plataforma.md → backend/src/main/java/br/com/vertice/carteira/cotacao/ProvedorCotacao.java
- `Consequências` --references--> `Acumulador`  [INFERRED]
  docs/adr/0003-preco-medio-ponderado-com-custos.md → backend/src/main/java/br/com/vertice/carteira/carteira/CalculadoraPosicao.java
- `Decisão` --references--> `UsuarioJwtConverter`  [INFERRED]
  docs/adr/0001-jwt-stateless-com-papel-conferido-no-banco.md → backend/src/main/java/br/com/vertice/carteira/security/UsuarioJwtConverter.java
- `2.3 Bug encontrado por um teste vermelho (08/12/2026)` --references--> `RegistroCvmFacadeTest`  [INFERRED]
  docs/tdd/TDD.md → backend/src/test/java/br/com/vertice/carteira/corretora/RegistroCvmFacadeTest.java
- `Segurança: área de admin × investidor` --references--> `SegurancaIntegrationTest`  [INFERRED]
  README.md → backend/src/test/java/br/com/vertice/carteira/security/SegurancaIntegrationTest.java

## Import Cycles
- None detected.

## Communities (128 total, 38 thin omitted)

### Community 0 - "org.springframework.web.bind.annotation.GetMapping"
Cohesion: 0.14
Nodes (10): AcaoController, AcaoRequest, PainelAdminController, PainelResponse, AuthController, CarteiraController, CorretoraController, OperacaoController (+2 more)

### Community 1 - "org.junit.jupiter.api.Test"
Cohesion: 0.12
Nodes (5): AcaoIntegrationTest, AuthIntegrationTest, Investidor, UsuarioAdminIntegrationTest, Scenario: Ação dos EUA convertida para reais

### Community 2 - "Corretora"
Cohesion: 0.07
Nodes (6): HistoricoCotacao, Carteira, Posicao, EntidadeAuditavel, Corretora, Usuario

### Community 3 - "with"
Cohesion: 0.06
Nodes (46): name, permissions, runs-on, steps, image, name, needs, permissions (+38 more)

### Community 4 - "@angular/core"
Cohesion: 0.21
Nodes (28): AvisosService, Acao, AtualizacaoCotacoes, Carteira, Corretora, CorretoraCvm, HistoricoCotacao, Operacao (+20 more)

### Community 5 - "environment"
Cohesion: 0.05
Nodes (43): build, depends_on, environment, expose, condition, environment, healthcheck, image (+35 more)

### Community 6 - "Usuario"
Cohesion: 0.07
Nodes (13): AuthDtos, AlterarSenhaRequest, CadastroRequest, LoginRequest, MeResponse, TokenResponse, ApiException, UsuarioDtos (+5 more)

### Community 7 - "RegistroCvmFacadeTest"
Cohesion: 0.12
Nodes (4): DadosCorretora, RegistroCvmFacade, CorretoraCvm, RegistroCvmFacadeTest

### Community 8 - "investidor.spec.ts"
Cohesion: 0.10
Nodes (26): Qualquer, AcaoDetalhePagina, InicioPagina, configurar(), dialogoCom(), Qualquer, ACAO, ACAO_EUA (+18 more)

### Community 9 - "RegrasSimplesTest.java"
Cohesion: 0.07
Nodes (10): Cnpj, JwtProperties, RegrasSimplesTest, AdminInitializerTest, Decisões que sustentam esses números, Desempenho e observabilidade (Módulo 13), Medição local (07/12/2026), O que é medido (+2 more)

### Community 10 - "ApiService"
Cohesion: 0.08
Nodes (6): ApiService, parametros(), FiltroPagina, Mercado, OperacaoRequest, Papel

### Community 11 - "org.springframework.transaction.annotation.Transactional"
Cohesion: 0.08
Nodes (14): CarteiraDtos, AtualizarCarteiraRequest, CarteiraRequest, CarteiraResponse, CarteiraResumoResponse, ResumoMoeda, CarteiraRepository, CarteiraService (+6 more)

### Community 12 - "publico.spec.ts"
Cohesion: 0.10
Nodes (13): mensagemDeErro(), ContaPagina, OperacaoDialogo, CadastroPagina, REGRAS_SENHA, senhaForte(), senhasIguais(), destinoSeguro() (+5 more)

### Community 13 - "spring"
Cohesion: 0.06
Nodes (31): name, cache-names, caffeine, type, spec, web, fail-on-unknown-properties, spring (+23 more)

### Community 14 - "with"
Cohesion: 0.06
Nodes (30): concurrency, cancel-in-progress, group, AGENT, ANTHROPIC_API_KEY, BASE, jobs, revisar (+22 more)

### Community 15 - "org.springframework.data.domain.Pageable"
Cohesion: 0.14
Nodes (5): HistoricoCotacaoResponse, AcaoRepository, HistoricoCotacaoRepository, PosicaoResponse, CorretoraRepository

### Community 16 - "app"
Cohesion: 0.07
Nodes (28): email, senha, app, admin, cambio, cotacoes, demo, jwt (+20 more)

### Community 18 - "SegurancaIntegrationTest"
Cohesion: 0.07
Nodes (15): ObservabilidadeIntegrationTest, SecurityHeadersIT, SegurancaIntegrationTest, ADR-0001 — JWT stateless com o papel conferido no banco a cada requisição, Alternativas, Consequências, Contexto, Decisão (+7 more)

### Community 19 - "SessaoService"
Cohesion: 0.12
Nodes (11): authInterceptor(), codigoDeErro(), configurar(), Me, SessaoUsuario, TokenResponse, SessaoService, Area (+3 more)

### Community 20 - "lombok.RequiredArgsConstructor"
Cohesion: 0.11
Nodes (20): AtualizacaoCotacoesResponse, AcaoService, AtualizadorCotacoesAgendado, AuthService, PosicaoRepository, Paginas, AdminInitializer, DemoDataSeeder (+12 more)

### Community 21 - "app.routes.ts"
Cohesion: 0.15
Nodes (11): App, appConfig, routes, adminGuard, AVISO_AREA_ADMIN, investidorGuard, raizGuard(), Tela (+3 more)

### Community 22 - "workflows-lint.yml"
Cohesion: 0.08
Nodes (23): concurrency, cancel-in-progress, group, jobs, lint, name, permissions, runs-on (+15 more)

### Community 25 - "Acao"
Cohesion: 0.05
Nodes (27): Acao, AcaoDtos, AcaoResponse, Conversao, Mercado, BRASIL, EUA, Moeda (+19 more)

### Community 26 - "V1__esquema_inicial.sql"
Cohesion: 0.29
Nodes (13): acoes, carteiras, corretoras, historico_cotacoes, ix_carteiras_corretora, ix_carteiras_usuario, ix_historico_acao_data, ix_operacoes_carteira_acao_data (+5 more)

### Community 28 - "MonitorIntegracoes"
Cohesion: 0.31
Nodes (8): BrapiProvedor, TwelveDataProvedor, BrapiClient, Resposta, Resultado, MonitorIntegracoes, TwelveDataClient, Cotacao

### Community 29 - "ProvedoresDeCotacaoTest"
Cohesion: 0.12
Nodes (11): ProvedoresDeCotacaoTest, Requirement: Atualização automática, Requirement: Cotação vem de fonte real por mercado, Requirement: Câmbio oficial com reserva, Requirement: Fallback sem inventar preço, Requirements, Scenario: API fora do ar, Scenario: Ação da B3 (+3 more)

### Community 30 - "ADR-0003 — Preço médio ponderado com custos; venda não altera o preço médio"
Cohesion: 0.14
Nodes (17): CalculadoraPosicaoTest, ADR-0003 — Preço médio ponderado com custos; venda não altera o preço médio, Alternativas, Consequências, Contexto, Decisão, Requirement: Isolamento entre investidores, Requirement: Preço médio ponderado inclui os custos da compra (+9 more)

### Community 32 - "CorretoraIntegrationTest"
Cohesion: 0.16
Nodes (5): CorretoraIntegrationTest, ADR-0006 — Fachadas (Facade) para CNPJ e CVM com fontes reserva, Alternativas, Consequências, Contexto

### Community 33 - ".registrar"
Cohesion: 0.22
Nodes (4): Builder, TipoOperacao, COMPRA, VENDA

### Community 37 - "app"
Cohesion: 0.12
Nodes (17): email, nome, senha, admin, autor, cambio, cors, jwt (+9 more)

### Community 38 - "rules"
Cohesion: 0.12
Nodes (16): category, cwe, owasp, metavariable, regex, pattern, metavariable-regex, pattern-either (+8 more)

### Community 40 - ".historicoDaCarteira"
Cohesion: 0.33
Nodes (3): CalculadoraPosicao, Acumulador, Resultado

### Community 43 - "datasource"
Cohesion: 0.15
Nodes (15): on-profile, demo, activate, password, url, username, habilitado, doc 1 (+7 more)

### Community 44 - "steps"
Cohesion: 0.12
Nodes (16): steps, AGENT, ANTHROPIC_API_KEY, continue-on-error, env, id, if, name (+8 more)

### Community 49 - "integracoes"
Cohesion: 0.13
Nodes (15): token, url, url, url, url, integracoes, brapi, brasil-api (+7 more)

### Community 50 - "CarteiraOperacaoIntegrationTest"
Cohesion: 0.27
Nodes (4): CarteiraOperacaoIntegrationTest, Requirement: Venda limitada à quantidade em carteira, Scenario: Fluxo completo pela API, Scenario: Venda maior que a posição

### Community 51 - "dependencies"
Cohesion: 0.13
Nodes (15): dependencies, @angular/common@^22.3.0, @angular/compiler@^22.3.0, @angular/core@^22.3.0, @angular/forms@^22.3.0, @angular/material@^22.3.2, @angular/platform-browser@^22.3.0, @angular/router@^22.3.0 (+7 more)

### Community 53 - "with"
Cohesion: 0.13
Nodes (15): AGENT, ANTHROPIC_API_KEY, TAG, steps, env, name, run, uses (+7 more)

### Community 56 - "management"
Cohesion: 0.14
Nodes (14): management, web, enabled, include, env, application, endpoints, info (+6 more)

### Community 57 - "RFC-001-arquitetura-da-plataforma.md"
Cohesion: 0.25
Nodes (3): Documentação do projeto — Vértice Invest, Relação com os módulos da disciplina, Especificações (SDD — Spec-Driven Development)

### Community 58 - "devDependencies"
Cohesion: 0.14
Nodes (14): devDependencies, @angular/build@^22.3.0, @angular/cli@^22.3.0, @angular/compiler-cli@^22.3.0, axe-core@^4.14.1, typescript@~6.0.2, vitest@^5.0.0, @vitest/coverage-v8@^5.1.2 (+6 more)

### Community 59 - "backend"
Cohesion: 0.15
Nodes (14): defaults, name, permissions, runs-on, run, defaults, name, permissions (+6 more)

### Community 65 - "notas-versao.yml"
Cohesion: 0.18
Nodes (10): concurrency, cancel-in-progress, group, name, on, push, permissions, tags (+2 more)

### Community 66 - "observabilidade.yml"
Cohesion: 0.17
Nodes (10): concurrency, cancel-in-progress, group, name, on, workflow_run, permissions, types (+2 more)

### Community 67 - "security.yml"
Cohesion: 0.17
Nodes (11): concurrency, cancel-in-progress, group, name, on, pull_request, push, schedule (+3 more)

### Community 68 - "steps"
Cohesion: 0.17
Nodes (12): AGENT, ANTHROPIC_API_KEY, GH_TOKEN, RUN_ID, env, name, run, uses (+4 more)

### Community 70 - "IntegracaoBase"
Cohesion: 0.14
Nodes (12): BrasilApiClient, Cnpj, CnpjWsClient, Cidade, Estabelecimento, Estado, Resposta, CvmDadosClient (+4 more)

### Community 71 - "doc 0"
Cohesion: 0.18
Nodes (11): nome, versao, doc 0, info, logging, console, app, br.com.vertice.carteira (+3 more)

### Community 72 - "RFC-001 — Arquitetura da plataforma Vértice Invest"
Cohesion: 0.18
Nodes (11): 1. Resumo, 2. Motivação, 3.1 Backend, 3.2 Frontend, 3.3 Integrações externas, 3. Proposta, 4. Alternativas consideradas, 5. Segurança (+3 more)

### Community 73 - "ci.yml"
Cohesion: 0.18
Nodes (10): concurrency, cancel-in-progress, group, jobs, perf-gate, name, name, needs (+2 more)

### Community 74 - "triagem.yml"
Cohesion: 0.18
Nodes (10): concurrency, cancel-in-progress, group, jobs, name, on, workflow_run, permissions (+2 more)

### Community 75 - "obs_digest.py"
Cohesion: 0.22
Nodes (3): carregar_k6(), main(), metricas_negocio()

### Community 81 - "package.json"
Cohesion: 0.20
Nodes (9): author, @angular/cdk@^22.3.2, material-icons@^1.13.14, name, packageManager, private, version, @angular/cdk (+1 more)

### Community 82 - "with"
Cohesion: 0.20
Nodes (10): with, cache, cache-dependency-path, distribution, java-version, name, node-version, path (+2 more)

### Community 83 - "opencode.json"
Cohesion: 0.20
Nodes (9): autoupdate, instructions, model, permission, bash, edit, webfetch, $schema (+1 more)

### Community 85 - "default"
Cohesion: 0.22
Nodes (9): config, cvmDados, default, read-timeout, connect-timeout, logger-level, read-timeout, spring.cloud.openfeign (+1 more)

### Community 86 - "Requirement: Investidor não abre telas de administrador"
Cohesion: 0.22
Nodes (9): Requirement: API administrativa exige papel ADMIN, Requirement: Investidor não abre telas de administrador, Requirements, Scenario: Administrador em rota de investidor, Scenario: Armazenamento do navegador adulterado, Scenario: Investidor chama a API de admin diretamente, Scenario: Sem login, Scenario: URL de admin colada pelo investidor (+1 more)

### Community 87 - "scripts"
Cohesion: 0.22
Nodes (9): scripts, build, format, format:check, ng, start, test, test:coverage (+1 more)

### Community 89 - "Vértice Invest — Carteira de Ações"
Cohesion: 0.29
Nodes (7): APIs externas usadas, Como rodar (desenvolvimento), Docker (ambiente completo), Módulos da disciplina, Segurança: área de admin × investidor, Testes e relatórios de cobertura, Vértice Invest — Carteira de Ações

### Community 91 - "PRD-001 — Vértice Invest: carteira de ações B3 + EUA"
Cohesion: 0.25
Nodes (8): 1. Problema, 2. Usuários, 3. Objetivos e métricas de sucesso, 4. Requisitos funcionais, 5. Requisitos não funcionais, 6. Fora do escopo (versão 1.0), 7. Riscos, PRD-001 — Vértice Invest: carteira de ações B3 + EUA

### Community 92 - "coverageThresholds"
Cohesion: 0.25
Nodes (8): branches, functions, lines, statements, coverageExclude, coverageReporters, coverageThresholds, options

### Community 93 - "frontend"
Cohesion: 0.25
Nodes (8): prefix, projectType, root, schematics, sourceRoot, frontend, style, @schematics/angular:component

### Community 94 - "Frontend"
Cohesion: 0.25
Nodes (7): Additional Resources, Building, Code scaffolding, Development server, Frontend, Running end-to-end tests, Running unit tests

### Community 96 - "steps"
Cohesion: 0.46
Nodes (8): steps, steps, steps, if, name, run, uses, working-directory

### Community 97 - "digest"
Cohesion: 0.25
Nodes (8): if, name, permissions, runs-on, jobs, digest, actions, contents

### Community 98 - "angular.json"
Cohesion: 0.29
Nodes (6): cli, packageManager, newProjectRoot, projects, $schema, version

### Community 99 - "build"
Cohesion: 0.29
Nodes (7): build, test, builder, configurations, defaultConfiguration, architect, builder

### Community 100 - "triagem"
Cohesion: 0.29
Nodes (7): triagem, actions, contents, if, name, permissions, runs-on

### Community 101 - "AGENTS.md — instruções para agentes de IA neste repositório"
Cohesion: 0.33
Nodes (5): AGENTS.md — instruções para agentes de IA neste repositório, Ao terminar, Comandos, Estrutura, Regras do projeto

### Community 103 - "distribution"
Cohesion: 0.33
Nodes (6): percentiles-histogram, slo, metrics, distribution, http.server.requests, http.server.requests

### Community 104 - "server"
Cohesion: 0.33
Nodes (6): server, include-message, include-stacktrace, error, port, shutdown

### Community 106 - "ADR-0010 — Angular standalone com signals e testes com Vitest + coverage-v8"
Cohesion: 0.33
Nodes (5): ADR-0010 — Angular standalone com signals e testes com Vitest + coverage-v8, Alternativas, Consequências, Contexto, Decisão

### Community 107 - "serve"
Cohesion: 0.33
Nodes (6): serve, proxyConfig, builder, configurations, defaultConfiguration, options

### Community 108 - "options"
Cohesion: 0.33
Nodes (6): options, assets, browser, inlineStyleLanguage, styles, tsConfig

### Community 111 - "notas"
Cohesion: 0.33
Nodes (6): jobs, notas, name, permissions, runs-on, contents

### Community 113 - "springdoc"
Cohesion: 0.40
Nodes (5): path, springdoc, api-docs, swagger-ui, path

### Community 114 - "cotacoes"
Cohesion: 0.40
Nodes (5): cotacoes, atraso-inicial, atualizacao-automatica, intervalo-atualizacao, simulador-habilitado

### Community 115 - "health"
Cohesion: 0.40
Nodes (5): health, probes, show-details, endpoint, enabled

### Community 116 - "tracing"
Cohesion: 0.40
Nodes (5): enabled, otlp, tracing, endpoint, export

### Community 117 - "[1.0.0] - 2026-12-08"
Cohesion: 0.40
Nodes (4): [1.0.0] - 2026-12-08, Adicionado, Changelog, Segurança

### Community 118 - "ADR-0002 — Dupla trava de autorização: guard no Angular + `ROLE_ADMIN` no backend"
Cohesion: 0.40
Nodes (5): ADR-0002 — Dupla trava de autorização: guard no Angular + `ROLE_ADMIN` no backend, Alternativas, Consequências, Contexto, Decisão

### Community 121 - "ADR-0007 — Dinheiro em `BigDecimal` e erros em ProblemDetail com código estável"
Cohesion: 0.50
Nodes (4): ADR-0007 — Dinheiro em `BigDecimal` e erros em ProblemDetail com código estável, Consequências, Contexto, Decisão

### Community 122 - "ADR-0008 — Flyway com H2 no desenvolvimento e PostgreSQL em produção"
Cohesion: 0.40
Nodes (4): ADR-0008 — Flyway com H2 no desenvolvimento e PostgreSQL em produção, Consequências, Contexto, Decisão

### Community 123 - "ADR-0009 — Atualização automática das cotações a cada 15 minutos"
Cohesion: 0.40
Nodes (5): ADR-0009 — Atualização automática das cotações a cada 15 minutos, Alternativas, Consequências, Contexto, Decisão

### Community 124 - "TDD — Desenvolvimento guiado por testes"
Cohesion: 0.25
Nodes (8): 1. O ciclo usado: vermelho → verde → refatorar, 2.2 URL de admin colada pelo investidor (`guards.spec.ts`, frontend), 2.3 Bug encontrado por um teste vermelho (08/12/2026), 2. Exemplos reais do projeto, 4. Portões de qualidade (85%), 5. Como rodar e abrir os relatórios, Números atuais (08/12/2026), TDD — Desenvolvimento guiado por testes

### Community 125 - "development"
Cohesion: 0.40
Nodes (5): development, buildTarget, extractLicenses, optimization, sourceMap

### Community 126 - "production"
Cohesion: 0.40
Nodes (5): production, budgets, buildTarget, optimization, outputHashing

### Community 128 - "security_gate.sh"
Cohesion: 0.70
Nodes (4): etapa(), ok(), ruim(), security_gate.sh script

### Community 129 - "on"
Cohesion: 0.50
Nodes (4): on, pull_request, push, branches

### Community 138 - "formatos.ts"
Cohesion: 0.18
Nodes (12): Moeda, CnpjPipe, dinheiro(), formatador(), formatadores, formatarCnpj(), FORMATOS, numero() (+4 more)

## Knowledge Gaps
- **9 isolated node(s):** `br.com.vertice:carteira-acoes-api`, `ADMIN`, `USER`, `BRASIL`, `EUA` (+4 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 613 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **38 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `ADR-0007 — Dinheiro em `BigDecimal` e erros em ProblemDetail com código estável` connect `ADR-0007 — Dinheiro em `BigDecimal` e erros em ProblemDetail com código estável` to `adr/README.md`, `ADR-0003 — Preço médio ponderado com custos; venda não altera o preço médio`, `RegrasSimplesTest.java`?**
  _High betweenness centrality (0.169) - this node is a cross-community bridge._
- **What connects `br.com.vertice:carteira-acoes-api`, `ADMIN`, `USER` to the rest of the system?**
  _9 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `org.springframework.web.bind.annotation.GetMapping` be split into smaller, more focused modules?**
  _Cohesion score 0.13793103448275862 - nodes in this community are weakly interconnected._
- **Why does `Consequências` connect `ADR-0007 — Dinheiro em `BigDecimal` e erros em ProblemDetail com código estável` to `SessaoService`?**
  _High betweenness centrality (0.163) - this node is a cross-community bridge._
- **Should `org.junit.jupiter.api.Test` be split into smaller, more focused modules?**
  _Cohesion score 0.1191553544494721 - nodes in this community are weakly interconnected._
- **Why does `codigoDeErro()` connect `SessaoService` to `ADR-0007 — Dinheiro em `BigDecimal` e erros em ProblemDetail com código estável`, `@angular/core`?**
  _High betweenness centrality (0.163) - this node is a cross-community bridge._
- **Should `Corretora` be split into smaller, more focused modules?**
  _Cohesion score 0.06699970614163973 - nodes in this community are weakly interconnected._