# Desempenho e observabilidade (Módulo 13)

## O que é medido

| Sinal | Como | Onde ver |
|-------|------|----------|
| Métricas HTTP (latência, status, `uri` como template) | Micrometer + Actuator | `GET /actuator/prometheus` (`http_server_requests_seconds_*`) |
| Métricas de negócio | contadores/timers próprios | `carteira_login_tentativas_total`, `carteira_operacoes_registradas_total`, `carteira_integracoes_chamadas_seconds` |
| Traços distribuídos | Micrometer Tracing → OpenTelemetry (OTLP) | Grafana/Tempo no `otel-lgtm` (`OTLP_ENABLED=true`) |
| Logs estruturados | ECS JSON com `trace.id` e `correlation.id` | saída do container / Loki |
| Saúde | liveness/readiness | `/actuator/health/liveness`, `/actuator/health/readiness` |

Subir a pilha local de observabilidade (Grafana + Prometheus + Tempo + Loki num container só):

```bash
docker compose -f deploy/docker-compose.yml --profile observabilidade up -d
# Grafana: http://localhost:3000  (admin/admin)
```

## SLOs e gate de desempenho

Os objetivos ficam em [`observability/slo.json`](../observability/slo.json) e são os mesmos
limiares do teste de carga [`perf/carteira.js`](../perf/carteira.js):

- p95 das listagens paginadas < **200 ms**
- p95 das consultas (resumo da carteira, `/me`) < **100 ms**
- taxa de falha HTTP < **1%**

Se o k6 violar um limiar, ele sai com código ≠ 0 e o job `perf-gate` do CI reprova.
`scripts/obs_digest.py` transforma o resumo do k6 + o scrape do Prometheus em um digest
markdown que o agente analisa (`.agents/prompts/obs-analise.md`).

## Medição local (07/12/2026)

Backend em perfil `dev` (H2), 10 usuários virtuais por ~65 s, máquina de desenvolvimento:

| Métrica | Medido | Limite | Situação |
|---------|--------|--------|----------|
| p95 listagem (`/api/acoes`, `/api/operacoes`) | 8,9 ms | 200 ms | OK |
| p95 consulta (`/resumo`, `/me`) | 9,0 ms | 100 ms | OK |
| Falhas HTTP | 0,00% (0 de 2.054) | 1% | OK |
| Checks | 100% (2.053) | 99% | OK |

## Decisões que sustentam esses números

1. **Paginação obrigatória com teto**: toda listagem recebe `Pageable` normalizado por
   `Paginas.normalizar` (padrão 20, máximo 100). Pedir `size=5000` devolve 100 itens — evita
   que um cliente derrube a API com uma página gigante (teste: `RegrasSimplesTest`).
2. **Sem N+1**: carteiras e operações usam `@EntityGraph`/`join fetch` (`CarteiraRepository`,
   `OperacaoRepository.cronologiaDaCarteira`), então o resumo de uma carteira faz um número
   fixo de consultas, não uma por operação.
3. **Cache das integrações externas** (Caffeine): cotações, câmbio PTAX e cadastro da CVM.
   A PTAX é consultada ~1 vez por janela de cache, não a cada resumo (no teste acima: 3 chamadas
   à PTAX para 513 resumos).
4. **Timeouts e fallback**: Feign com timeout curto; se Brapi/Twelve Data falham, o simulador
   cobre só tickers conhecidos; se a PTAX falha, usa a taxa de reserva — a API não fica presa
   esperando um terceiro.
5. **`open-in-view: false`**: nenhuma consulta escondida acontece durante a serialização do JSON.

Reproduzir:

```bash
docker run --rm -i -e BASE_URL=http://host.docker.internal:8085 grafana/k6:2.3.0 run - < perf/carteira.js
```
