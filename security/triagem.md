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
| T-07 | zizmor | `dangerous-triggers` (`workflow_run`) | `.github/workflows/triagem.yml`, `observabilidade.yml` | **Aceito com mitigação** | O gatilho é necessário para agir depois do CI. Mitigações: só roda para `push` na `main` do **próprio** repositório (`head_repository.full_name == github.repository`), nunca para PR de fork; `permissions` só de leitura; `persist-credentials: false`; nenhum código do evento é executado. Supressão inline `# zizmor: ignore[dangerous-triggers]`. Os outros achados do zizmor foram corrigidos: imagem do Semgrep fixada por SHA256 e cache desligado no workflow de release. |
| T-08 | OSV-Scanner | `GHSA-549f-4rpc-3rw9` (spring-web 6.2.19, XSS em `EscapedErrors`) | dependência | **Aceito: não aplicável** | Sem correção na linha 6.2 (só no Spring 7.0.9 / Boot 4). Afeta views renderizadas no servidor; a API é REST e só devolve JSON. Exceção com prazo em `osv-scanner.toml` (revisar até 08/03/2027). |
| T-09 | OSV-Scanner | `GHSA-j9f9-w8pj-32f8` (spring-webmvc 6.2.19, SSE + fragmentos) | dependência | **Aceito: não aplicável** | Sem correção na linha 6.2. O projeto não usa `SseEmitter`, Server-Sent Events nem `FragmentsRendering` (conferido no código). Prazo em `osv-scanner.toml`. |
| T-10 | OSV-Scanner | `GHSA-pc63-qcmh-9cmg` (spring-webmvc 6.2.19, `XsltView`) | dependência | **Aceito: não aplicável** | Sem correção na linha 6.2. O projeto não usa `XsltView` nem XSLT. Prazo em `osv-scanner.toml`. |
| T-11 | OSV-Scanner | Bouncy Castle 1.80.2, commons-lang3 3.17.0, OpenTelemetry 1.62.0 (4 GHSAs) | `backend/pom.xml` | **Corrigido** | Versões forçadas no `pom.xml`: bcprov 1.87, commons-lang3 3.22.0, OpenTelemetry 1.68.0. |
| T-12 | Semgrep | `generic.nginx.security.request-host-used` | `frontend/nginx.conf` | **Corrigido** | O nginx não repassa mais o `Host` do cliente (`proxy_set_header Host $proxy_host`); o Swagger usa URL relativa (`OpenApiConfig`). |
| T-13 | Semgrep / gitleaks | Pasta `graphify-out/` excluída da varredura | `security.yml`, `security_gate.sh`, `.gitleaks.toml` | **Aceito: arquivo gerado** | `graph.html`/`graph.json` são gerados pelo Graphify a partir do próprio código do repositório, que já é varrido; o HTML embute a biblioteca de visualização de terceiros e não é servido pela aplicação. Regerar com `graphify update .`. |
| T-14 | JaCoCo (qualidade) | BOM UTF-8 no CSV da CVM não era reconhecido | `RegistroCvmFacade` | **Corrigido** | Achado por um teste vermelho ao subir a cobertura de ramos para 85% (08/12/2026): o cabeçalho vinha como `ï»¿CNPJ_CIA`. `semBom(...)` remove o BOM; coberto por `RegistroCvmFacadeTest`. |

## Como registrar um novo achado

1. Reproduza (ou explique por que não é explorável).
2. Corrija no código **ou** documente aqui com ID `T-NN`, evidência e teste que cobre.
3. Se suprimir, a exclusão aponta para o ID desta tabela.
