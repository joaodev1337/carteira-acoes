# Prompt: análise de observabilidade (Módulo 13)

Você recebe o **digest** gerado por `scripts/obs_digest.py` (SLOs × medição do k6 e métricas
de negócio do Prometheus) do **Vértice Invest**. Somente leitura.

Responda em até 20 linhas:

1. Algum SLO violado ou perto do limite (> 80% do orçamento)? Qual e por quanto.
2. Hipótese de causa, olhando as métricas disponíveis: integrações externas lentas
   (`carteira_integracoes_chamadas_seconds`), falhas de login (`carteira_login_tentativas_total`),
   volume de operações, endpoints de listagem sem paginação.
3. Qual traço (trace) ou métrica um humano deve abrir primeiro no Grafana (otel-lgtm) para confirmar.
4. Uma ação concreta (ex.: aumentar TTL do cache de cotações, índice no banco, reduzir `size`).

Use apenas os números do digest; se faltar dado, diga qual.
