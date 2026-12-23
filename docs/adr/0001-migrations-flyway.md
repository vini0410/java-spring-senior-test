# ADR 0001 — Migrations com Flyway

**Status:** aceita pela pessoa responsável em 2026-12-23. Ainda não implementada.

## Contexto

O perfil local usa H2 e criação automática de schema; o perfil `prod` usa
PostgreSQL e `ddl-auto=update`. O projeto precisa de evolução de schema
versionada e controlada. Durante o desenvolvimento os testes usarão H2; na V1
o perfil `prod` será validado com PostgreSQL local isolado.

## Decisão

Usar Flyway para migrations versionadas em `src/main/resources/db/migration/`.
A implementação, dependências e scripts ficam para uma etapa futura. O alvo é
que produção não utilize `ddl-auto=update`; Hibernate poderá validar o schema.

## Alternativas e consequências

- **Liquibase:** também atende à necessidade de migrations, mas foi preterido em
  favor de scripts SQL versionados com Flyway.
- **Hibernate `ddl-auto=update`:** é o baseline atual, mas não registra uma
  sequência de migrations revisáveis; não será o mecanismo alvo em produção.
- As migrations precisarão ser revisadas e testadas, incluindo banco vazio e
  atualizações. H2 não comprova compatibilidade com PostgreSQL.
- A transição de banco existente, a execução operacional, permissões e estratégia
  de recuperação ainda precisam ser planejadas antes de uso real. Não presumir
  baseline automático nem alterar dados existentes sem plano validado.
