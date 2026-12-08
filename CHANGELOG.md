# Changelog

Todas as mudanças relevantes do Vértice Invest. Formato: [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/),
versões: [SemVer](https://semver.org/lang/pt-BR/).

## [1.0.0] - 2026-12-08
### Adicionado
- Carteiras de ações da B3 e dos EUA com compra, venda, preço médio ponderado e lucro
  realizado/não realizado; consolidação em reais pela PTAX do Banco Central.
- Cotações via Brapi (B3) e Twelve Data (EUA), com simulador de contingência só para tickers conhecidos.
- Corretoras validadas no cadastro da CVM, com dados cadastrais da BrasilAPI/CNPJ.ws.
- Área administrativa (usuários, corretoras, catálogo de ações, painel) separada da área do investidor.
- Frontend Angular 22 com Material e ApexCharts; relatórios de cobertura JaCoCo e Vitest (v8).
- Observabilidade: Actuator, Prometheus, tracing OpenTelemetry, logs ECS, SLOs e teste de carga k6.
- Pipelines de CI, segurança (Semgrep, gitleaks, SpotBugs, OSV, ZAP) e agentes de IA somente leitura.

### Segurança
- JWT HS256 com papel confirmado no servidor; guards de rota que devolvem o investidor à própria área.
- Limite de tentativas de login, BCrypt 12, política de senha forte, cabeçalhos de segurança.
