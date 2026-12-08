# ADR-0003 — Preço médio ponderado com custos; venda não altera o preço médio

- **Status:** Aceito · 07/12/2026
- **Código:** `backend/.../carteira/CalculadoraPosicao.java`
- **Testes:** `CalculadoraPosicaoTest` (`precoMedioIncluiOsCustosDaCompra`, `vendaRealizaLucroSemMudarOPrecoMedio`, `vendaTotalZeraOCustoEmCarteira`), `CarteiraOperacaoIntegrationTest.fluxoCompletoComPrecoMedioELucro`

## Contexto

O preço médio é o número mais importante da carteira: dele saem o lucro realizado (na venda) e
o não realizado (pela cotação atual). Planilhas costumam errar em dois pontos: não somam os
custos da compra e recalculam o preço médio quando há venda.

## Decisão

Usar o **custo médio ponderado**, numa classe pura e sem dependências (`CalculadoraPosicao`):

- **Compra:** quantidade += qtd; custo em carteira += valor bruto + corretagem + impostos + outros custos.
- **Preço médio** = custo em carteira ÷ quantidade (8 casas, arredondamento `HALF_UP`).
- **Venda:** baixa `qtd × preço médio` do custo; **o preço médio não muda**; o lucro realizado
  é a receita líquida da venda menos o custo baixado.
- **Venda total:** baixa exatamente o custo restante (evita resíduo de arredondamento).
- **Não realizado** = quantidade × cotação atual − custo em carteira.

Exemplo (o mesmo do teste): compra de 10 ações a R$ 20,00 → preço médio R$ 20,00. Venda de 4 a
R$ 25,00 com R$ 2,00 de custos → lucro realizado = 98 − 80 = R$ 18,00; restam 6 ações e o
preço médio **continua R$ 20,00**.

## Alternativas

| Alternativa | Motivo da recusa |
|-------------|------------------|
| PEPS/FIFO | Não é o método usado no Brasil para ações na apuração do investidor pessoa física |
| Preço médio sem custos | Superestima o lucro |
| Calcular no banco (SQL) | Regra difícil de testar e de ler |

## Consequências

- (+) Regra testável em milissegundos, sem Spring nem banco (ciclo TDD rápido).
- (+) O mesmo `Acumulador` gera o histórico com o preço médio após cada operação.
- (−) A posição é recalculada a partir das operações (aceitável no volume de uma pessoa física).
