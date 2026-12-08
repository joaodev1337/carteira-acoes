# PRD-001 — Vértice Invest: carteira de ações B3 + EUA

| Campo | Valor |
|-------|-------|
| Autor | João Augusto |
| Status | Aprovado · implementado na versão 1.0.0 |
| Data | 07/12/2026 |
| Documentos ligados | [RFC-001](../rfc/RFC-001-arquitetura-da-plataforma.md), [ADRs](../adr/README.md), [specs](../sdd/README.md) |

## 1. Problema

Quem investe em ações da B3 e dos EUA costuma controlar compras e vendas em planilhas.
Isso gera três dores:

1. **Preço médio errado**: esquecer de somar corretagem e taxas, ou recalcular o preço médio
   numa venda (o que é incorreto), distorce o lucro e o imposto.
2. **Moedas misturadas**: ações dos EUA estão em dólar; somar com reais sem converter não
   mostra o patrimônio verdadeiro.
3. **Cotação desatualizada**: o valor da carteira só é real se a cotação também for.

## 2. Usuários

| Perfil | Quem é | O que precisa |
|--------|--------|---------------|
| **Investidor** (papel `USER`) | Pessoa física que investe por uma ou mais corretoras | Registrar operações, ver preço médio, lucro e patrimônio consolidado em reais |
| **Administrador** (papel `ADMIN`) | Quem mantém a plataforma | Gerenciar usuários, o catálogo de ações e as corretoras validadas na CVM |

## 3. Objetivos e métricas de sucesso

| Objetivo | Como medir | Meta |
|----------|-----------|------|
| Cálculo financeiro confiável | Testes do preço médio e do lucro (unitários + fluxo completo) | 100% dos cenários da spec passando |
| Separação rígida de perfis | Investidor que cola URL de admin volta para a própria área; API devolve 403 | 0 acessos indevidos nos testes |
| Qualidade verificável | Cobertura de linhas **e** ramos no back e no front | ≥ 85% (portão que quebra o build) |
| Resposta rápida | p95 das requisições no teste de carga k6 | < 200 ms (medido: ~9 ms) |

## 4. Requisitos funcionais

| ID | Requisito | Perfil |
|----|-----------|--------|
| RF-01 | Cadastro público cria **sempre** um investidor; login com e-mail e senha forte | todos |
| RF-02 | Criar, renomear e excluir carteiras, cada uma ligada a uma corretora | Investidor |
| RF-03 | Registrar **compra** e **venda** com quantidade, preço, corretagem, impostos e outros custos | Investidor |
| RF-04 | Calcular **preço médio ponderado** (custos incluídos), lucro realizado e não realizado | Investidor |
| RF-05 | Impedir venda acima da quantidade em carteira | Investidor |
| RF-06 | Consolidar o patrimônio em **reais** pela PTAX do Banco Central | Investidor |
| RF-07 | Mostrar cotação real (Brapi para B3, Twelve Data para EUA) e atualizá-la sozinha | todos |
| RF-08 | Painel administrativo: usuários (ativar, desativar, papel), ações e corretoras | Admin |
| RF-09 | Validar corretora pelo CNPJ (Receita) e pelo registro na CVM | Admin |
| RF-10 | Investidor nunca acessa telas nem rotas de API administrativas | — |

## 5. Requisitos não funcionais

- **Segurança**: JWT assinado; papel confirmado no banco a cada requisição; senha forte;
  limite de tentativas de login; cabeçalhos de segurança; erros sem detalhes internos.
- **Precisão**: valores monetários em `BigDecimal` (nunca `double`).
- **Resiliência**: se uma API externa cair, a tela continua funcionando (fontes reserva).
- **Qualidade**: portões de cobertura de 85% e análise estática de segurança no CI.
- **Acessibilidade**: telas verificadas com axe-core nos testes do frontend.

## 6. Fora do escopo (versão 1.0)

- Cálculo e emissão de DARF/imposto de renda.
- Dividendos, desdobramentos e grupamentos.
- Ordens de compra reais em corretoras (o sistema só registra operações já feitas).

## 7. Riscos

| Risco | Mitigação |
|-------|-----------|
| APIs gratuitas limitam tickers (Brapi sem token: 4 ações; Twelve Data `demo`: só AAPL) | Variáveis `BRAPI_TOKEN` e `TWELVE_DATA_API_KEY`; simulador marcado `SIMULADO` apenas para tickers conhecidos |
| Escalada de privilégio pelo navegador | Dupla trava: guard no Angular + `ROLE_ADMIN` no backend ([ADR-0002](../adr/0002-dupla-trava-de-autorizacao.md)) |
