# Spec — Carteira, operações e preço médio

**Capacidade:** registrar compras e vendas e calcular a posição de cada ação.
**Origem:** PRD-001 (RF-03, RF-04, RF-05) · decisão em [ADR-0003](../adr/0003-preco-medio-ponderado-com-custos.md).

## Requirements

### Requirement: Preço médio ponderado inclui os custos da compra

O sistema DEVE calcular o preço médio como (valor bruto + corretagem + impostos + outros custos)
÷ quantidade, somando todas as compras.

#### Scenario: Duas compras com custos
- **DADO** uma carteira sem a ação
- **QUANDO** o investidor compra 100 ações a R$ 10,00 e depois 100 a R$ 12,00, com R$ 5,00 de custos em cada compra
- **ENTÃO** o preço médio é (1.005 + 1.205) ÷ 200 = **R$ 11,05** e o custo em carteira é R$ 2.210,00

> Teste: `CalculadoraPosicaoTest.precoMedioIncluiOsCustosDaCompra`

#### Scenario: Sem operações
- **DADO** uma ação sem operações
- **QUANDO** a posição é calculada
- **ENTÃO** quantidade, preço médio e lucros são zero

> Teste: `CalculadoraPosicaoTest.semOperacoesTudoZerado`

### Requirement: Venda realiza lucro sem alterar o preço médio

O sistema DEVE baixar da posição o custo proporcional ao preço médio e NÃO DEVE recalcular o
preço médio numa venda.

#### Scenario: Venda parcial com lucro
- **DADO** 10 ações compradas a R$ 20,00 (preço médio R$ 20,00)
- **QUANDO** o investidor vende 4 a R$ 25,00 pagando R$ 2,00 de custos
- **ENTÃO** o lucro realizado é 98 − 80 = **R$ 18,00**, restam 6 ações e o preço médio **continua R$ 20,00**
- **E** com a cotação a R$ 30,00 o lucro não realizado é 6 × 30 − 120 = R$ 60,00

> Teste: `CalculadoraPosicaoTest.vendaRealizaLucroSemMudarOPrecoMedio`

#### Scenario: Venda total
- **DADO** uma posição aberta
- **QUANDO** o investidor vende toda a quantidade
- **ENTÃO** o custo em carteira volta exatamente a zero (sem resíduo de arredondamento)

> Teste: `CalculadoraPosicaoTest.vendaTotalZeraOCustoEmCarteira`

### Requirement: Venda limitada à quantidade em carteira

O sistema DEVE recusar uma venda maior que a quantidade disponível com o código
`QUANTIDADE_INSUFICIENTE`.

#### Scenario: Venda maior que a posição
- **DADO** um investidor com uma posição aberta
- **QUANDO** ele tenta vender mais ações do que tem
- **ENTÃO** a API recusa com o código `QUANTIDADE_INSUFICIENTE`

> Teste: `CarteiraOperacaoIntegrationTest.compraSemPrecoUsaACotacaoAtual`

#### Scenario: Fluxo completo pela API
- **DADO** um investidor autenticado com uma carteira
- **QUANDO** ele compra em datas diferentes e vende parte
- **ENTÃO** a carteira mostra o preço médio de compra (R$ 32,10), o preço médio de venda (R$ 36,00) e o lucro

> Teste: `CarteiraOperacaoIntegrationTest.fluxoCompletoComPrecoMedioELucro`

### Requirement: Isolamento entre investidores

O sistema DEVE impedir que um investidor veja ou opere a carteira de outro.

#### Scenario: Carteira de outra pessoa
- **DADO** a carteira do investidor A
- **QUANDO** o investidor B tenta consultá-la ou registrar uma operação nela
- **ENTÃO** a API responde como recurso inexistente

> Teste: `CarteiraOperacaoIntegrationTest.outroInvestidorNaoVeNemOperaACarteira`
