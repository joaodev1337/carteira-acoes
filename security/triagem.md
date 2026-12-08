# Triagem de achados de segurança — Vértice Invest

Cada achado das ferramentas do gate (`scripts/security_gate.sh`) é **corrigido** ou, se for
falso positivo, **justificado aqui** com uma exclusão estreita (arquivo/regra específicos —
nunca uma categoria inteira). Processo descrito em `.agents/prompts/triagem-seguranca.md`.

| ID | Ferramenta | Regra | Local | Veredito | Ação |
|----|-----------|-------|-------|----------|------|
| T-01 | SpotBugs/FindSecBugs | `HRS_REQUEST_PARAMETER_TO_HTTP_HEADER` | `observability/CorrelationIdFilter` | **Falso positivo** | O `X-Correlation-Id` só é devolvido depois de casar com `[A-Za-z0-9-]{8,64}`; CR/LF é recusado e trocado por UUID. Teste: `ObservabilidadeIntegrationTest.devolveOuGeraIdentificadorDeCorrelacao`. Exclusão em `backend/spotbugs-exclude.xml` restrita à classe + padrão. |
| T-02 | gitleaks | `generic-api-key` | `application.yml` (perfil dev), `application-test.yml` | **Aceito (dev/teste)** | Segredos fixos só existem nos perfis `dev`/`test`; o perfil `prod` exige `JWT_SECRET` (sem padrão) e a aplicação **não sobe** com segredo < 32 bytes (`JwtProperties`). Allowlist literal em `.gitleaks.toml`. |
| T-03 | SpotBugs/FindSecBugs | `PREDICTABLE_RANDOM` | `config/DemoDataSeeder` | **Corrigido** | `java.util.Random` trocado por oscilação determinística (seno). Não havia uso criptográfico, mas o achado foi eliminado em vez de suprimido. |
| T-04 | Revisão manual | Enumeração de usuários no login | `auth/AuthService` | **Corrigido** | Mesma mensagem para e-mail inexistente e senha errada + comparação BCrypt contra hash falso (tempo constante). |
| T-05 | Revisão manual | Força bruta no login | `security/LimitadorLogin` | **Corrigido** | Janela deslizante: 5 tentativas / 5 min por e-mail → 429 `MUITAS_TENTATIVAS`. |
| T-06 | Revisão manual | Escalada de privilégio por URL (frontend) | `frontend/src/app/core/guards.ts` | **Corrigido** | Guard confirma o papel em `/api/auth/me` (não confia no `sessionStorage`); investidor que cola URL de admin volta para `/inicio`. Backend devolve 403 de qualquer forma. Testes: `guards.spec.ts`, `SegurancaIntegrationTest`. |

## Como registrar um novo achado

1. Reproduza (ou explique por que não é explorável).
2. Corrija no código **ou** documente aqui com ID `T-NN`, evidência e teste que cobre.
3. Se suprimir, a exclusão aponta para o ID desta tabela.
