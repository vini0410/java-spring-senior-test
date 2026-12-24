# ADR 0004 — Versionamento da API por URI

**Status:** aprovado pela pessoa responsável em 2026-12-24 e implementado para
as rotas de negócio.

## Contexto e decisão

O enunciado lista caminhos como `/employees` e considera versionamento um
diferencial, sem esclarecer explicitamente o uso de um caminho base. A pessoa
responsável interpretou que a base é indiferente e escolheu expor as rotas de
negócio apenas sob `/api/v1`, por exemplo `GET /api/v1/employees`. Essa
escolha foi revisada pela pessoa responsável em 2026-12-24; a interpretação
permanece sujeita à avaliação da entrega.

A escolha inicial preservava os caminhos anteriores como aliases; antes de
commitar o versionamento, a pessoa responsável decidiu removê-los. As rotas
sem prefixo passam a retornar `404`, e clientes existentes precisam acrescentar
`/api/v1`. Schemas, validações, status e efeitos das operações versionadas
permanecem os mesmos. O OpenAPI documenta somente as rotas versionadas.
As rotas de infraestrutura, como `/actuator/health`, `/v3/api-docs` e
`/swagger-ui/index.html`, não são versionadas por este prefixo.

## Alternativas e consequências

- Versionar por cabeçalho preservaria as URLs, mas tornaria a versão menos
  explícita na URI. A pessoa responsável escolheu o prefixo `/api/v1`.
- Preservar os aliases evitaria quebrar clientes anteriores; foram removidos
  por decisão da pessoa responsável, com o custo de migração dessas chamadas.
- Uma futura versão incompatível exige decisão explícita sobre contrato,
  implementação e coexistência. A presença de `/api/v1` não garante
  compatibilidade automática nem implementa uma `/api/v2`.
