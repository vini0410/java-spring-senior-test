# ADR 0001 — Migrations com Flyway

**Status:** aceita pela pessoa responsável em 2026-12-23. Migration inicial
implementada e testada em PostgreSQL isolado; transição de banco existente
fora do escopo desta entrega.

## Contexto

O perfil local usa H2 e criação automática de schema; o perfil `prod` usava
PostgreSQL e `ddl-auto=update` quando a decisão foi tomada. O projeto precisa de evolução de schema
versionada e controlada. Durante o desenvolvimento os testes usarão H2; na V1
o perfil `prod` será validado com PostgreSQL local isolado.

## Decisão

Usar Flyway para migrations versionadas em `src/main/resources/db/migration/`.
O perfil `prod` aplica a primeira migration em schema vazio e usa
`ddl-auto=validate`; o perfil `local` mantém `create-drop` e desativa Flyway.
Não há baseline automático para schema preexistente.

## Alternativas e consequências

- **Liquibase:** também atende à necessidade de migrations, mas foi preterido em
  favor de scripts SQL versionados com Flyway.
- **Hibernate `ddl-auto=update`:** era o baseline, mas não registra uma
  sequência de migrations revisáveis e foi removido do perfil `prod`.
- A primeira migration foi testada em PostgreSQL isolado com banco vazio.
  Atualizações futuras também precisarão ser revisadas e testadas; H2 não
  comprova compatibilidade com PostgreSQL.
- A transição de banco existente está fora do escopo desta entrega. Qualquer uso
  real futuro exigiria planejamento de permissões e recuperação; não presumir
  baseline automático nem alterar dados existentes sem plano validado.
