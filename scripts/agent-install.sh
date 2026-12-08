#!/usr/bin/env bash
# Instala a CLI do agente com versão FIXADA (Módulo 12: cadeia de suprimentos reproduzível).
set -euo pipefail

AGENT="${AGENT:-opencode}"
OPENCODE_VERSAO="1.19.6"
CLAUDE_CODE_VERSAO="2.1.337"
CODEX_VERSAO="0.174.0"

case "$AGENT" in
  # opencode precisa do postinstall (liga o binário da plataforma); a versão continua fixada
  opencode) npm install --global "opencode-ai@${OPENCODE_VERSAO}" ;;
  claude)   npm install --global "@anthropic-ai/claude-code@${CLAUDE_CODE_VERSAO}" ;;
  codex)    npm install --global --ignore-scripts "@openai/codex@${CODEX_VERSAO}" ;;
  omp)      echo "omp: usar a imagem fornecida pelo curso" ;;
  *)        echo "AGENT desconhecido: $AGENT" >&2; exit 2 ;;
esac
echo "agente $AGENT instalado"
