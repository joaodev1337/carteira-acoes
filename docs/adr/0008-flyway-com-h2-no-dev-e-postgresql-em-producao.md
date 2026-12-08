# ADR-0008 — Flyway com H2 no desenvolvimento e PostgreSQL em produção

- **Status:** Aceito · 07/12/2026
- **Código:** `backend/src/main/resources/db/migration/V1__esquema_inicial.sql`, `application.yml` (perfis `dev`, `test`, `prod`), `deploy/docker-compose.yml`

## Contexto

Quem clona o projeto precisa rodá-lo sem instalar banco; produção precisa de um banco robusto.

## Decisão

O esquema é criado **só pelo Flyway** (`ddl-auto: validate`, o Hibernate apenas confere). No
perfil `dev` usa-se **H2 em arquivo** no modo PostgreSQL, com dados de demonstração; nos
testes, H2 em memória; em `prod`, **PostgreSQL** (Docker Compose), com credenciais por
variáveis de ambiente.

## Consequências

- (+) `mvnw spring-boot:run` funciona sem nenhuma instalação extra.
- (+) O mesmo script SQL roda nos três ambientes; o compose comprovou o perfil `prod`.
- (−) Recursos exclusivos do PostgreSQL ficam de fora para manter compatibilidade com o H2.
