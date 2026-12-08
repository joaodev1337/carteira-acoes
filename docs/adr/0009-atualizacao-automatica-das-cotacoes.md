# ADR-0009 — Atualização automática das cotações a cada 15 minutos

- **Status:** Aceito · 08/12/2026
- **Código:** `acao/AtualizadorCotacoesAgendado.java`, `application.yml` (`app.cotacoes.*`)
- **Testes:** `AtualizadorCotacoesAgendadoTest`, `AcaoIntegrationTest.atualizaTodasAsCotacoesContandoFalhas`

## Contexto

A cotação gravada no banco só era renovada quando alguém pedia (botão de atualizar ou
cadastro). Assim o valor da carteira podia ficar dias atrasado em relação à bolsa.

## Decisão

Ligar por padrão um agendamento (`@Scheduled`) que atualiza todas as ações **20 segundos
após a subida** e depois **a cada 15 minutos**. Tudo é configurável por variável de ambiente:
`COTACOES_AUTO`, `COTACOES_INTERVALO` e `COTACOES_ATRASO_INICIAL`. Nos testes o agendamento
fica desligado, para não depender de rede.

## Alternativas

| Alternativa | Motivo da recusa |
|-------------|------------------|
| Consultar a API a cada tela aberta | Estoura rapidamente o limite dos planos gratuitos |
| Intervalo de 1 minuto | Gasta cota sem ganho real (as APIs gratuitas já têm atraso) |

## Consequências

- (+) O valor exibido acompanha o mercado sem ação do usuário.
- (−) Cada ciclo consome chamadas da cota gratuita (com ~10 ações, cerca de 40 por hora).
