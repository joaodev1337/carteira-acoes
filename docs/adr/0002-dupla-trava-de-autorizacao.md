# ADR-0002 — Dupla trava de autorização: guard no Angular + `ROLE_ADMIN` no backend

- **Status:** Aceito · 07/12/2026
- **Código:** `frontend/src/app/core/guards.ts`, `frontend/src/app/app.routes.ts`, `backend/.../security/SecurityConfig.java`
- **Testes:** `guards.spec.ts` ("INVESTIDOR que cola a URL /admin/usuarios volta para /inicio com aviso"), `SegurancaIntegrationTest.investidorNaoAcessaNenhumaRotaAdministrativa`

## Contexto

O requisito RF-10 do PRD diz que o investidor nunca acessa a área administrativa. O cenário
de teste mais comum é: o administrador copia a URL de uma tela de admin e um investidor logado
cola essa URL no navegador. Esconder botões não basta.

## Decisão

Duas travas independentes:

1. **Frontend:** todas as rotas `/admin/**` usam `adminGuard` em `canActivate` **e**
   `canActivateChild`. O guard pergunta ao servidor (`GET /api/auth/me`) qual é o papel; se
   não for `ADMIN`, redireciona para `/inicio` e mostra o aviso "Área restrita ao
   administrador". Sem sessão, vai para `/login?returnUrl=...`. O caminho inverso também vale:
   um admin em rota de investidor vai para `/admin`.
2. **Backend:** `/api/usuarios/**`, `/api/admin/**` e a escrita de ações e corretoras exigem
   `ROLE_ADMIN`; qualquer outro papel recebe **403**.

## Alternativas

| Alternativa | Motivo da recusa |
|-------------|------------------|
| Guard lendo o papel do `sessionStorage` | O usuário pode editar o armazenamento e se passar por admin |
| Só esconder os links do menu | A URL colada continuaria abrindo a tela |
| Só proteger a API | A tela de admin abriria vazia e com erros, o que é uma experiência ruim e ainda vaza a estrutura |

## Consequências

- (+) Mesmo que o frontend seja burlado, os dados continuam protegidos pela API.
- (+) O comportamento é provado por teste nos dois lados.
- (−) Uma chamada extra a `/api/auth/me` na navegação para áreas protegidas.
