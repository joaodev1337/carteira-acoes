# ADR-0004 — Provedores de cotação (Strategy) com fallback e simulador marcado

- **Status:** Aceito · 07/12/2026
- **Código:** `cotacao/ProvedorCotacao.java` (interface), `BrapiProvedor`, `TwelveDataProvedor`, `SimuladorProvedor`, `CotacaoService`
- **Testes:** `CotacaoUnitTest`, `ProvedoresDeCotacaoTest`, `AcaoIntegrationTest.provedorForaDoArUsaOSimuladorParaTickerConhecido`

## Contexto

Cada mercado tem uma API diferente (Brapi para a B3, Twelve Data para os EUA), os planos
gratuitos têm limites, e qualquer API pode sair do ar no meio de uma apresentação.

## Decisão

Padrão **Strategy**: a interface `ProvedorCotacao` define `nome()`, `atende(mercado)` e
`consultar(ticker)`. O `CotacaoService` percorre os provedores **reais** que atendem o mercado.
O `SimuladorProvedor` só entra quando os reais estão **indisponíveis**, só para tickers do
catálogo conhecido, e grava a fonte como `SIMULADO`, que aparece na tela. Ticker inexistente
(404 da API) nunca recebe preço inventado.

## Alternativas

| Alternativa | Motivo da recusa |
|-------------|------------------|
| `if/else` por mercado dentro do serviço | Cada fonte nova mexeria no serviço (fere aberto/fechado) |
| Falhar a tela quando a API cai | Experiência ruim e dependência total de terceiros |
| Simular qualquer ticker | Inventaria preço para ação que não existe |

## Consequências

- (+) Somar uma nova fonte (ex.: outra API dos EUA) é criar uma classe, sem tocar no resto.
- (+) A origem do preço é sempre visível (`BRAPI`, `TWELVE_DATA` ou `SIMULADO`).
- (−) Sem token, a Brapi responde só PETR4, MGLU3, VALE3 e ITUB4, e a Twelve Data `demo` só AAPL;
  as outras ações ficam com `SIMULADO` até configurar `BRAPI_TOKEN` e `TWELVE_DATA_API_KEY`.
