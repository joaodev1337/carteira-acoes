# ADRs — Registros de decisão de arquitetura

Cada ADR registra **uma** decisão: o contexto, o que foi decidido, as alternativas e as
consequências. Um ADR aceito não é editado; se a decisão mudar, cria-se outro que o substitui.

| Nº | Decisão | Status |
|----|---------|--------|
| [0001](0001-jwt-stateless-com-papel-conferido-no-banco.md) | JWT stateless com o papel conferido no banco a cada requisição | Aceito |
| [0002](0002-dupla-trava-de-autorizacao.md) | Dupla trava de autorização: guard no Angular + `ROLE_ADMIN` no backend | Aceito |
| [0003](0003-preco-medio-ponderado-com-custos.md) | Preço médio ponderado com custos; venda não altera o preço médio | Aceito |
| [0004](0004-provedores-de-cotacao-com-fallback-e-simulador.md) | Provedores de cotação (Strategy) com fallback e simulador marcado | Aceito |
| [0005](0005-consolidacao-em-reais-pela-ptax.md) | Patrimônio consolidado em reais pela PTAX do Banco Central | Aceito |
| [0006](0006-fachadas-para-cnpj-e-cvm-com-fontes-reserva.md) | Fachadas (Facade) para CNPJ e CVM com fontes reserva | Aceito |
| [0007](0007-dinheiro-em-bigdecimal-e-erros-problemdetail.md) | Dinheiro em `BigDecimal` e erros em ProblemDetail com código estável | Aceito |
| [0008](0008-flyway-com-h2-no-dev-e-postgresql-em-producao.md) | Flyway com H2 no desenvolvimento e PostgreSQL em produção | Aceito |
| [0009](0009-atualizacao-automatica-das-cotacoes.md) | Atualização automática das cotações a cada 15 minutos | Aceito |
| [0010](0010-angular-standalone-signals-e-vitest.md) | Angular standalone com signals e testes com Vitest + coverage-v8 | Aceito |

Modelo usado: *Contexto → Decisão → Alternativas → Consequências*.
