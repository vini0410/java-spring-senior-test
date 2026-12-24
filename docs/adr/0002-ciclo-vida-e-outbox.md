# ADR 0002 — Ciclo de vida e entrega de eventos

**Status:** decisões aprovadas pela pessoa responsável e implementadas em
2026-12-23, com testes em H2 e PostgreSQL isolados; operação real fora de escopo.
Em 2026-12-24, o [ADR 0003](0003-outbox-kafka.md) substituiu a decisão de
processar sem broker; as demais decisões abaixo permanecem. A rota de
inativação passou a usar a base `/api/v1` conforme o
[ADR 0004](0004-versionamento-api.md).

## Decisões

- `DELETE /employees/{id}` deve inativar logicamente, preservando o colaborador.
- A transição aprovada é `ACTIVE` para `INACTIVE`. A repetição da inativação é
  idempotente, sem reativação neste escopo.
- As consultas existentes devem retornar somente colaboradores ativos.
- A V1 deve usar outbox local, processamento assíncrono e histórico idempotente
  por evento, sem depender de um broker externo.
- Eventos com falha devem ser tentados até três vezes, com intervalo de 30
  segundos. Após o limite, devem ser marcados como falhos para recuperação
  manual controlada no banco.
- Histórico e eventos processados devem ser mantidos por tempo indeterminado na
  V1, sem limpeza automática.

## Contexto e consequências

O baseline anterior excluía fisicamente e usava eventos Spring em memória.
Outbox grava a mudança e o evento na mesma transação; o consumidor tolera
reentrega e não duplica o histórico. Diferentemente
de Spring Events em memória, eventos persistidos podem ser retomados após uma
queda. Um broker externo permitiria consumidores independentes, mas exige
infraestrutura adicional e não elimina a necessidade de entrega confiável entre
banco e broker.

O processador local usa lock pessimista e reserva temporária com token; o
histórico e a conclusão compartilham uma transação. O README documenta a
recuperação manual testada em H2 e PostgreSQL isolados. Os testes automatizados
também exercitaram inativações simultâneas e processamento da outbox em
PostgreSQL isolado. Alertas, migração de dados existentes e operação real estão
fora do escopo desta entrega; o perfil `prod` não está pronto para uso real.
