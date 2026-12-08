# Especificações (SDD — Spec-Driven Development)

No SDD a especificação vem **antes** do código e guia tanto a implementação quanto os testes.
Cada especificação usa o formato do OpenSpec (Módulo 7):

- `### Requirement:` descreve uma regra com **DEVE** (obrigatório);
- `#### Scenario:` descreve um exemplo verificável com **DADO / QUANDO / ENTÃO**;
- cada cenário aponta para o **teste automatizado** que o comprova (rastreabilidade).

| Especificação | Capacidade | Cenários |
|---------------|-----------|----------|
| [carteira-e-preco-medio.md](carteira-e-preco-medio.md) | Operações de compra e venda, preço médio e lucro | 7 |
| [controle-de-acesso.md](controle-de-acesso.md) | Perfis investidor × administrador (front e back) | 7 |
| [cotacoes-e-cambio.md](cotacoes-e-cambio.md) | Cotação real, fallback, simulador e PTAX | 6 |

Fluxo usado: **spec → cenário → teste vermelho → código → teste verde → refatorar**
(ver [TDD.md](../tdd/TDD.md)).
