# Spec — Controle de acesso (investidor × administrador)

**Capacidade:** cada perfil só acessa a própria área, no navegador e na API.
**Origem:** PRD-001 (RF-01, RF-08, RF-10) · decisões em [ADR-0001](../adr/0001-jwt-stateless-com-papel-conferido-no-banco.md) e [ADR-0002](../adr/0002-dupla-trava-de-autorizacao.md).

## Requirements

### Requirement: Investidor não abre telas de administrador

O sistema DEVE redirecionar para `/inicio`, com o aviso "Área restrita ao administrador", todo
investidor que acessar uma rota `/admin/**`, inclusive colando a URL na barra de endereço.

#### Scenario: URL de admin colada pelo investidor
- **DADO** um investidor logado
- **QUANDO** ele cola `http://localhost:4200/admin/usuarios` no navegador
- **ENTÃO** continua na tela do investidor (`/inicio`) e vê o aviso

> Teste: `guards.spec.ts` — "INVESTIDOR que cola a URL /admin/usuarios volta para /inicio com aviso"

#### Scenario: Armazenamento do navegador adulterado
- **DADO** um investidor que editou o `sessionStorage` para dizer "ADMIN"
- **QUANDO** ele tenta abrir uma tela de admin
- **ENTÃO** vale o papel informado pelo servidor e ele é redirecionado

> Teste: `guards.spec.ts` — "o papel vale o que o SERVIDOR disser, mesmo com sessionStorage adulterado para ADMIN"

#### Scenario: Administrador em rota de investidor
- **DADO** um administrador logado
- **QUANDO** ele abre `/inicio`
- **ENTÃO** é levado para `/admin`

> Teste: `guards.spec.ts` — "ADMIN em rota de investidor é levado ao painel admin"

#### Scenario: Sem login
- **DADO** um visitante sem sessão
- **QUANDO** ele abre uma rota protegida
- **ENTÃO** vai para `/login?returnUrl=<rota pedida>`

> Teste: `guards.spec.ts` — "sem login vai para /login guardando a URL pedida"

### Requirement: API administrativa exige papel ADMIN

O sistema DEVE responder 403 para investidores em `/api/usuarios/**`, `/api/admin/**` e na
escrita de ações e corretoras.

#### Scenario: Investidor chama a API de admin diretamente
- **DADO** um token válido de investidor
- **QUANDO** ele chama qualquer rota administrativa
- **ENTÃO** recebe 403

> Teste: `SegurancaIntegrationTest.investidorNaoAcessaNenhumaRotaAdministrativa`

### Requirement: Papel e status vêm do banco

O sistema DEVE ignorar papéis gravados no token e consultar o usuário a cada requisição.

#### Scenario: Token adulterado
- **DADO** um JWT modificado para dizer que o usuário é admin
- **QUANDO** ele é usado
- **ENTÃO** a requisição é recusada

> Teste: `SegurancaIntegrationTest.tokenAdulteradoParaAdminEhRecusado`

#### Scenario: Usuário desativado
- **DADO** um investidor com token válido
- **QUANDO** o administrador o desativa
- **ENTÃO** a próxima requisição dele é recusada

> Teste: `SegurancaIntegrationTest.usuarioDesativadoPerdeOAcessoNaHora`
