# ADR 0003 — Publicação da outbox no Kafka

**Status:** decisão aprovada pela pessoa responsável em 2026-12-24 e
implementada para execução local. Substitui apenas a decisão do
[ADR 0002](0002-ciclo-vida-e-outbox.md) de consumir a outbox sem broker.
Inativação, tentativas de publicação e retenção no banco permanecem.

## Contexto e decisão

Manter a gravação da alteração do colaborador e do evento na mesma transação
do banco. Um processador reserva a outbox e publica pela porta
`EmployeeEventPublisher`; o adaptador Kafka envia ao tópico configurado com o
ID do colaborador como chave. Após confirmação do broker, o processador marca
o registro `PROCESSED`, desde que ainda possua a reserva.

Um consumidor Kafka na aplicação grava o histórico idempotente por `eventId`.
Sua transação de banco termina antes da confirmação do offset. O fluxo direto
da outbox para o histórico foi substituído; não há dois caminhos de consumo.
O Compose usa um broker KRaft local com um nó, sem autenticação, apenas para
desenvolvimento e testes.

## Consequências

- A entrega é pelo menos uma vez: pode haver duplicação entre a confirmação do
  Kafka e a atualização da outbox, ou entre o commit do histórico e o offset.
  Consumidores devem deduplicar usando `eventId`.
- A chave agrupa mensagens do colaborador na mesma partição enquanto a
  configuração de partições não mudar. Concorrência ou retry na outbox podem
  alterar a ordem de publicação; ordem por colaborador não é garantida.
- O estado `PROCESSED` confirma publicação, não consumo pelo histórico nem
  processamento por outros grupos. Após três falhas de publicação, a outbox
  exige recuperação manual. O consumidor retenta falhas sem limite e uma
  mensagem inválida pode bloquear sua partição; não há DLQ ou alertas.
- O tópico, offsets e mensagens dependem da retenção e dos dados do Kafka.
  Uma instância H2 descartável não deve compartilhar offsets persistentes sem
  planejar replay ou um grupo distinto. O broker local de um nó não oferece
  alta disponibilidade e não é configuração de produção.
- Eventos já marcados `PROCESSED` pelo consumidor direto anterior não são
  publicados retroativamente. Qualquer replay de dados existentes exige plano
  específico e não faz parte desta entrega.
- O payload JSON é versionado e contém identificadores, tipo, instante e
  status; não inclui nome ou e-mail. Sua evolução requer compatibilidade entre
  publicadores e consumidores.
- A alternativa de processar diretamente no banco foi substituída para usar
  uma das tecnologias previstas no desafio e permitir consumidores Kafka
  independentes. CDC com Debezium foi preterido nesta entrega por acrescentar
  infraestrutura; Kafka não elimina a necessidade da outbox e da deduplicação.
