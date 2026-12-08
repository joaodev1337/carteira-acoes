#!/usr/bin/env bash
# =============================================================================
# Gate de segurança local (Módulo 11) — Vértice Invest
#   1. SAST ........ Semgrep (p/java, p/secrets, p/owasp-top-ten + regras próprias)
#   2. Segredos .... gitleaks (histórico do git + árvore de trabalho)
#   3. Bytecode .... SpotBugs + Find Security Bugs (só categoria SECURITY reprova)
#   4. SCA ......... CycloneDX (SBOM) + OSV-Scanner (dependências com CVE)
#
# Uso:   ./scripts/security_gate.sh            (precisa de Docker e Java 17+)
# Saída: relatórios em security/relatorios/ e veredito APROVADO/REPROVADO.
# =============================================================================
set -uo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
REL="$RAIZ/security/relatorios"
mkdir -p "$REL"
cd "$RAIZ" || exit 2

SEMGREP_IMG="semgrep/semgrep:1.157.0"
GITLEAKS_IMG="zricethezav/gitleaks:v8.30.1"
OSV_IMG="ghcr.io/google/osv-scanner:v2.6.0"
CYCLONEDX="org.cyclonedx:cyclonedx-maven-plugin:2.9.1"

falhas=()
etapa() { printf '\n\033[1;36m▶ %s\033[0m\n' "$1"; }
ok()    { printf '  \033[32m✔ %s\033[0m\n' "$1"; }
ruim()  { printf '  \033[31m✘ %s\033[0m\n' "$1"; falhas+=("$1"); }

etapa "1/4 SAST — Semgrep"
if docker run --rm -v "$RAIZ:/src" -w /src "$SEMGREP_IMG" semgrep scan \
    --metrics=off --error --quiet \
    --config p/java --config p/secrets --config p/owasp-top-ten \
    --config semgrep-rules/ \
    --exclude 'semgrep-rules/*.java' --exclude 'graphify-out' --exclude 'frontend/node_modules' --exclude 'backend/target' \
    --sarif --output security/relatorios/semgrep.sarif; then
  ok "Semgrep sem achados bloqueantes"
else
  ruim "Semgrep encontrou problemas (security/relatorios/semgrep.sarif)"
fi

etapa "2/4 Segredos — gitleaks"
if docker run --rm -v "$RAIZ:/repo" "$GITLEAKS_IMG" detect --source /repo \
    --config /repo/.gitleaks.toml --redact --no-banner \
    --report-format sarif --report-path /repo/security/relatorios/gitleaks.sarif; then
  ok "Nenhum segredo vazado"
else
  ruim "gitleaks encontrou segredo (security/relatorios/gitleaks.sarif)"
fi

etapa "3/4 Bytecode — SpotBugs + Find Security Bugs"
if (cd backend && ./mvnw -B -q -DskipTests compile spotbugs:check); then
  ok "SpotBugs sem achados de SECURITY"
else
  ruim "SpotBugs reprovou (backend/target/spotbugsXml.xml)"
fi

etapa "4/4 Dependências — SBOM CycloneDX + OSV-Scanner"
if (cd backend && ./mvnw -B -q -DskipTests "$CYCLONEDX:makeAggregateBom" -DoutputFormat=json) \
   && cp backend/target/bom.json "$REL/sbom-backend.cdx.json" \
   && docker run --rm -v "$RAIZ:/src" "$OSV_IMG" scan source \
        --lockfile /src/frontend/package-lock.json \
        --sbom /src/security/relatorios/sbom-backend.cdx.json \
        --format table; then
  ok "Sem dependências com vulnerabilidade conhecida"
else
  ruim "OSV-Scanner encontrou CVE em dependência (ver saída acima)"
fi

echo
if [ ${#falhas[@]} -eq 0 ]; then
  printf '\033[1;42m APROVADO \033[0m  gate de segurança passou nas 4 etapas\n'
  exit 0
fi
printf '\033[1;41m REPROVADO \033[0m  %d etapa(s) falharam:\n' "${#falhas[@]}"
printf '   - %s\n' "${falhas[@]}"
echo "Triagem: siga .agents/prompts/triagem-seguranca.md e registre em security/triagem.md"
exit 1
