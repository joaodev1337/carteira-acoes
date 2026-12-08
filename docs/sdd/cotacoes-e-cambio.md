# Spec — Cotações e câmbio

**Capacidade:** mostrar o preço real das ações e consolidar em reais.
**Origem:** PRD-001 (RF-06, RF-07) · decisões em [ADR-0004](../adr/0004-provedores-de-cotacao-com-fallback-e-simulador.md), [ADR-0005](../adr/0005-consolidacao-em-reais-pela-ptax.md) e [ADR-0009](../adr/0009-atualizacao-automatica-das-cotacoes.md).

## Requirements

### Requirement: Cotação vem de fonte real por mercado

O sistema DEVE consultar a Brapi para ações da B3 e a Twelve Data para ações dos EUA, gravando
a fonte e o horário da cotação.

#### Scenario: Ação da B3
- **DADO** a Brapi respondendo PETR4 a R$ 42,18
- **QUANDO** a cotação é consultada
- **ENTÃO** o preço é R$ 42,18, com fonte `BRAPI` e o horário informado pela API

> Teste: `ProvedoresDeCotacaoTest.brapiUsaONomeLongoEAHoraDaCotacaoEEnviaOToken`, `AcaoIntegrationTest.brapiResponde`

#### Scenario: Ação dos EUA convertida para reais
- **DADO** a Twelve Data respondendo AAPL em dólar
- **QUANDO** a ação é cadastrada
- **ENTÃO** a cotação aparece em USD e também em BRL pela PTAX

> Teste: `AcaoIntegrationTest.cadastraAcaoDosEuaPelaTwelveDataEConverteParaReal`

### Requirement: Fallback sem inventar preço

O sistema DEVE usar o simulador só quando as fontes reais estiverem indisponíveis, só para
tickers conhecidos, marcando a fonte como `SIMULADO`; NÃO DEVE criar preço para ticker inexistente.

#### Scenario: API fora do ar
- **DADO** a Brapi indisponível
- **QUANDO** a cotação de um ticker conhecido é pedida
- **ENTÃO** o preço vem do simulador com fonte `SIMULADO`

> Teste: `AcaoIntegrationTest.provedorForaDoArUsaOSimuladorParaTickerConhecido`

#### Scenario: Ticker inexistente
- **DADO** a API respondendo 404 para o ticker
- **QUANDO** a cotação é pedida
- **ENTÃO** nenhuma cotação é devolvida

> Teste: `ProvedoresDeCotacaoTest.brapiTickerInexistenteOuSemResultadosDevolveVazio`, `ProvedoresDeCotacaoTest.twelveDataSimboloInexistenteDevolveVazio`

### Requirement: Atualização automática

O sistema DEVE atualizar todas as cotações periodicamente (padrão: a cada 15 minutos).

#### Scenario: Ciclo agendado
- **DADO** a aplicação no ar
- **QUANDO** o intervalo configurado passa
- **ENTÃO** todas as ações são atualizadas e falhas são contadas, sem interromper as demais

> Testes: `AtualizadorCotacoesAgendadoTest.cadaExecucaoAtualizaTodasAsAcoes`, `AcaoIntegrationTest.atualizaTodasAsCotacoesContandoFalhas`

### Requirement: Câmbio oficial com reserva

O sistema DEVE usar a PTAX de venda mais recente e, se ela falhar, a taxa de reserva configurada.

#### Scenario: PTAX indisponível
- **DADO** a API do BCB sem resposta válida
- **QUANDO** o câmbio é consultado
- **ENTÃO** a taxa de reserva é usada com fonte `RESERVA`

> Testes: `CotacaoUnitTest.ptaxForaDoArOuVaziaUsaATaxaDeReserva`, `ProvedoresDeCotacaoTest.ptaxSemListaOuSemCotacaoValidaUsaATaxaDeReserva`
