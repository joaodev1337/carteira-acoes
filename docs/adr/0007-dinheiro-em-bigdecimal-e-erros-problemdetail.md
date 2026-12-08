# ADR-0007 — Dinheiro em `BigDecimal` e erros em ProblemDetail com código estável

- **Status:** Aceito · 07/12/2026
- **Código:** `common/GlobalExceptionHandler.java`, `common/ApiException.java`, entidades `Operacao`/`Acao`; pipe `dinheiro` no frontend
- **Testes:** `RegrasSimplesTest`, `CalculadoraPosicaoTest`, testes de integração que conferem `codigo`

## Contexto

Valores financeiros não podem ter erro de arredondamento, e o frontend precisa reagir a erros
específicos (ex.: ticker duplicado) sem depender do texto da mensagem.

## Decisão

- Todo valor monetário é `BigDecimal` no Java e `NUMERIC` no banco; a exibição usa sempre o
  pipe `dinheiro` (pt-BR, R$ ou US$).
- Erros seguem o **ProblemDetail (RFC 9457)** com um campo `codigo` estável
  (`TICKER_DUPLICADO`, `QUANTIDADE_INSUFICIENTE`, `MUITAS_TENTATIVAS`...). Pilha de erro e
  mensagens internas nunca são expostas.

## Consequências

- (+) Cálculos exatos e erros tratáveis pelo código no frontend (`codigoDeErro()`).
- (−) `BigDecimal` exige `compareTo` em vez de `equals`; coberto nos testes.
