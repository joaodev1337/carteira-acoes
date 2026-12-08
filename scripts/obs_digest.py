#!/usr/bin/env python3
"""
Digest de observabilidade (Módulo 13) — Vértice Invest.

Junta o resumo do k6 (--summary-export) e, opcionalmente, um scrape do /actuator/prometheus
num relatório markdown curto, comparando com os SLOs de observability/slo.json. O relatório é
a entrada do prompt .agents/prompts/obs-analise.md (o agente lê números, não logs brutos).

Uso:
  python3 scripts/obs_digest.py k6-resumo.json [prometheus.txt] > digest.md
Sai com código 1 se algum SLO coberto pelo k6 foi violado.
"""
import json
import re
import sys
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent


def carregar_k6(caminho):
    dados = json.loads(Path(caminho).read_text(encoding="utf-8"))
    metricas = dados.get("metrics", {})

    def p95(nome):
        m = metricas.get(nome, {})
        return m.get("p(95)") or m.get("values", {}).get("p(95)")

    falhas = metricas.get("http_req_failed", {})
    taxa_falha = falhas.get("value", falhas.get("rate", falhas.get("values", {}).get("rate", 0.0)))
    return {
        "p95_listagem_ms": p95("http_req_duration{tipo:listagem}"),
        "p95_consulta_ms": p95("http_req_duration{tipo:consulta}"),
        "taxa_falha": taxa_falha,
        "requisicoes": metricas.get("http_reqs", {}).get("count"),
    }


def metricas_negocio(caminho):
    if not caminho:
        return {}
    texto = Path(caminho).read_text(encoding="utf-8")
    totais = {}
    for linha in texto.splitlines():
        m = re.match(r"^(carteira_[a-z_]+)\{([^}]*)\}\s+([0-9.eE+-]+)$", linha)
        if m:
            chave = f"{m.group(1)}{{{m.group(2)}}}"
            totais[chave] = float(m.group(3))
    return totais


def main():
    if len(sys.argv) < 2:
        print(__doc__)
        return 2
    slo = json.loads((RAIZ / "observability" / "slo.json").read_text(encoding="utf-8"))
    alvos = {s["id"]: s for s in slo["slos"]}
    k6 = carregar_k6(sys.argv[1])
    negocio = metricas_negocio(sys.argv[2] if len(sys.argv) > 2 else None)

    linhas = [
        f"# Digest de observabilidade — {slo['servico']}",
        "",
        "| SLO | Objetivo | Medido (k6) | Situação |",
        "|-----|----------|-------------|----------|",
    ]
    violou = False

    def linha(nome, objetivo, medido, ok):
        nonlocal violou
        violou = violou or not ok
        situacao = "OK" if ok else "VIOLADO"
        linhas.append(f"| {nome} | {objetivo} | {medido} | {situacao} |")

    lim_l = alvos["latencia-listagem"]["objetivo_ms"]
    lim_c = alvos["latencia-consulta"]["objetivo_ms"]
    pl, pc, tf = k6["p95_listagem_ms"], k6["p95_consulta_ms"], k6["taxa_falha"] or 0.0
    linha("p95 listagem", f"< {lim_l} ms", f"{pl:.1f} ms" if pl else "—", pl is None or pl < lim_l)
    linha("p95 consulta", f"< {lim_c} ms", f"{pc:.1f} ms" if pc else "—", pc is None or pc < lim_c)
    linha("taxa de falha", "< 1%", f"{tf * 100:.2f}%", tf < 0.01)

    linhas += ["", f"Requisições no teste: {k6['requisicoes'] or '—'}"]
    if negocio:
        linhas += ["", "## Métricas de negócio (Prometheus)", ""]
        linhas += [f"- `{k}` = {v:g}" for k, v in sorted(negocio.items())]

    print("\n".join(linhas))
    return 1 if violou else 0


if __name__ == "__main__":
    sys.exit(main())
