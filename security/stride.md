# Modelo de ameaças (STRIDE) — Vértice Invest

Fronteiras de confiança: **navegador ⇄ API** (internet), **API ⇄ banco** (rede interna),
**API ⇄ provedores externos** (Brapi, Twelve Data, PTAX/BCB, BrasilAPI, CNPJ.ws, CVM).

| Ameaça | Exemplo no sistema | Mitigação implementada | Onde / teste |
|--------|--------------------|------------------------|--------------|
| **S**poofing (falsificar identidade) | Forjar um JWT de admin | JWT HS256 assinado com segredo ≥ 32 bytes, emissor validado, expiração de 60 min; usuário recarregado do banco a cada requisição (desativado ⇒ 401) | `SecurityConfig`, `UsuarioJwtConverter` · `SegurancaIntegrationTest` |
| **S**poofing | Força bruta de senha | Limite de 5 tentativas/5 min por e-mail (429), BCrypt custo 12, política de senha forte | `LimitadorLogin`, `PoliticaSenha` · `AuthIntegrationTest` |
| **T**ampering (adulterar dados) | Mudar `papel: ADMIN` no `sessionStorage` ou no corpo do cadastro | Papel vem do banco, nunca do cliente; `fail-on-unknown-properties` recusa campos extras (mass assignment) | `UsuarioJwtConverter`, `application.yml` · `guards.spec.ts`, `AuthIntegrationTest` |
| **T**ampering | Operação concorrente deixando posição negativa | `@Version` (lock otimista) em `Posicao` + checagem de quantidade | `Posicao` · `CarteiraOperacaoIntegrationTest` |
| **R**epudiation (negar ação) | "Não fui eu que mudei o perfil" | Log estruturado (ECS) com `correlation.id`, usuário e evento (`papel_alterado`, `operacao_registrada`, `login_realizado`) | `UsuarioService`, `OperacaoService`, `CorrelationIdFilter` |
| **I**nformation disclosure | Stack trace no erro; investidor ler carteira de outro | ProblemDetail sem stack (`include-stacktrace: never`); dono-ou-404 nas carteiras; DTOs (regra Semgrep `controller-returns-entity`) | `GlobalExceptionHandler`, `CarteiraService` · `CarteiraOperacaoIntegrationTest` |
| **I**nformation disclosure | Actuator expondo `env`/`heapdump` | Só `health`, `info`, `prometheus` expostos | `application.yml` · `ObservabilidadeIntegrationTest` |
| **D**enial of service | Página com 1.000.000 de itens; API externa lenta | Tamanho de página limitado a 100; timeouts no Feign; cache Caffeine de cotações/câmbio; leitura do ZIP da CVM limitada a 20 MB | `Paginas`, `RegistroCvmFacade` · `RegrasSimplesTest` |
| **E**levation of privilege | Investidor colar URL `/admin/usuarios` | Frontend: guard devolve para `/inicio`; Backend: `hasRole('ADMIN')` em `/api/usuarios/**`, `/api/admin/**` e escrita de ações/corretoras (403) | `guards.ts`, `SecurityConfig` · `guards.spec.ts`, `SegurancaIntegrationTest` |
| **E**levation of privilege | Admin rebaixar a si mesmo e ficar sem admin | Bloqueado: auto-rebaixamento, auto-desativação e "zero admins ativos" | `UsuarioService` · `UsuarioAdminIntegrationTest` |
