# Arquitetura implementada

O diagrama representa a implementação atual, não o desenho alvo completo.
As setas indicam chamadas ou acesso a dados; não representam entrega a sistemas
externos.

```mermaid
flowchart LR
    client["Cliente HTTP"] --> controller["Controller REST: /api/v1"]
    controller --> services["Casos de uso"]
    services --> domain["Domínio"]
    services --> ports["Portas de persistência"]
    ports --> jpa["Adaptadores JPA"]

    subgraph database["Banco configurado"]
        organization[("Departamentos, cargos e colaboradores")]
        outbox[("Outbox")]
        history[("Histórico")]
    end

    jpa --> organization
    jpa --> outbox
    polling["Agendador local"] --> outbox
    polling --> processor["Processador da outbox"]
    processor --> outbox
    processor --> publisher["Porta e adaptador Kafka"]
    publisher --> kafka["Kafka"]
    kafka --> consumer["Consumidor Kafka"]
    consumer --> history
    flyway["Flyway no perfil prod"] -. "migration inicial" .-> database
```

Na criação e na inativação de colaboradores, o adaptador grava a mudança e o
evento da outbox na mesma transação. Após o commit, o agendador identifica
eventos elegíveis e chama o processador, que publica no Kafka antes de concluir
a outbox. O consumidor grava o histórico em transação separada e confirma o
offset depois. Reentregas são deduplicadas pelo ID do evento. As reservas e
tentativas da outbox estão no [ADR 0002](adr/0002-ciclo-vida-e-outbox.md);
a integração Kafka e seus limites estão no [ADR 0003](adr/0003-outbox-kafka.md).

O perfil `local` usa H2 em memória e não executa Flyway. O perfil `prod` usa
PostgreSQL, aplica a migration em schema vazio e valida o schema com Hibernate.
O Compose completo executa aplicação, PostgreSQL e Kafka em containers distintos.
Esse perfil é usado para validação local, não para produção real.

Kafka permite consumidores independentes, mas o projeto só implementa o
consumidor de histórico. A entrega é pelo menos uma vez e não há garantia de
ordem por colaborador, DLQ ou alertas. Swagger/OpenAPI e Actuator estão
disponíveis sem autenticação; a API não deve ser exposta fora de ambiente
controlado.

Referências: [estrutura atual e alvo](../project_structure.md),
[especificação](spec.md), [operação e API](../README.md) e
[decisão sobre migrations](adr/0001-migrations-flyway.md).
