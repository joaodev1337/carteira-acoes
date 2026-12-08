# ADR-0001 — JWT stateless com o papel conferido no banco a cada requisição

- **Status:** Aceito · 07/12/2026
- **Código:** `security/SecurityConfig.java`, `security/UsuarioJwtConverter.java`, `security/TokenService.java`
- **Testes:** `SegurancaIntegrationTest` (`tokenAdulteradoParaAdminEhRecusado`, `usuarioDesativadoPerdeOAcessoNaHora`, `papelVemDoBancoEPromocaoValeImediatamente`)

## Contexto

A API é consumida por um SPA. Precisamos autenticar sem sessão no servidor, mas um token
emitido para um usuário não pode continuar valendo como "admin" depois que ele for rebaixado
ou desativado.

## Decisão

Usar o **OAuth2 Resource Server** do Spring com JWT **HS256** (segredo ≥ 32 bytes, validade
configurável). O token carrega só o identificador do usuário (`sub`). A cada requisição, o
`UsuarioJwtConverter` busca o usuário no banco; se não existir ou estiver inativo, o token é
recusado; o **papel vem do banco**, não do token.

## Alternativas

| Alternativa | Motivo da recusa |
|-------------|------------------|
| Sessão HTTP com cookie | Estado no servidor e necessidade de CSRF |
| Papel dentro do JWT (claim `roles`) | Rebaixamento só valeria quando o token expirasse |
| Lista negra de tokens | Mais infraestrutura para o mesmo efeito da consulta por id |

## Consequências

- (+) Revogação imediata: desativar ou rebaixar vale na próxima requisição.
- (+) Um token adulterado com `"papel":"ADMIN"` não ganha nada (o claim é ignorado).
- (−) Uma consulta por id a cada requisição (barata: chave primária, medida no k6 com p95 ≈ 9 ms).
