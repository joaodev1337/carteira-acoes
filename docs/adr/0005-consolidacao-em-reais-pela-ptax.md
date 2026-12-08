# ADR-0005 — Patrimônio consolidado em reais pela PTAX do Banco Central

- **Status:** Aceito · 07/12/2026
- **Código:** `cotacao/CambioService.java`, `acao/AcaoDtos.Conversao`
- **Testes:** `CotacaoUnitTest.ptaxPegaACotacaoDeVendaMaisRecente`, `ProvedoresDeCotacaoTest.ptaxSemListaOuSemCotacaoValidaUsaATaxaDeReserva`, `CarteiraOperacaoIntegrationTest.carteiraComAcaoDosEuaConsolidaEmReais`

## Contexto

Uma carteira pode ter ações em reais e em dólares. Somar moedas diferentes não diz quanto o
investidor tem.

## Decisão

Converter valores em USD para BRL pela **PTAX de venda** mais recente (API Olinda do BCB,
janela dos últimos 10 dias para cobrir fins de semana e feriados), com cache de 5 minutos.
Se a PTAX não responder, usar uma **taxa de reserva** configurável (`CAMBIO_TAXA_RESERVA`) e
marcar a fonte como `RESERVA`. Cada valor convertido mostra a taxa e a data usadas.

## Alternativas

| Alternativa | Motivo da recusa |
|-------------|------------------|
| Câmbio comercial de APIs privadas | A PTAX é a referência oficial e gratuita |
| Mostrar cada moeda separada, sem consolidar | Não responde "quanto eu tenho" |

## Consequências

- (+) Número oficial e auditável (taxa e data visíveis).
- (−) A PTAX é publicada em dias úteis; no fim de semana vale a da última sexta-feira.
