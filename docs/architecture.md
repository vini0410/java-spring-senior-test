# Arquitetura implementada

O diagrama representa a implementação atual, não o desenho alvo completo.
As setas indicam chamadas ou acesso a dados; não representam entrega a sistemas
externos.

```mermaid
flowchart LR
    client["Cliente HTTP"] --> controller["Controller REST"]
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
    processor --> consumer["Consumidor local"]
    consumer --> history
    flyway["Flyway no perfil prod"] -. "migration inicial" .-> database
```

Na criação e na inativação de colaboradores, o adaptador grava a mudança e o
evento da outbox na mesma transação. Após o commit, o agendador identifica
eventos elegíveis e chama o processador local. O consumidor grava o histórico;
essa gravação e a conclusão do evento compartilham uma transação. O processador
usa reserva, tentativas e deduplicação conforme o
[ADR 0002](adr/0002-ciclo-vida-e-outbox.md).

O perfil `local` usa H2 em memória e não executa Flyway. O perfil `prod` usa
PostgreSQL, aplica a migration em schema vazio e valida o schema com Hibernate.
O Compose completo executa a aplicação e o PostgreSQL em containers distintos.
Esse perfil é usado para validação local, não para produção real.

Não há broker, porta de publicação externa ou entrega a consumidores externos.
A aceitação da outbox local frente às tecnologias citadas nos requisitos segue
em aberto. Swagger/OpenAPI e Actuator estão disponíveis sem autenticação; a API
não deve ser exposta fora de ambiente controlado.

Referências: [estrutura atual e alvo](../project_structure.md),
[especificação](spec.md), [operação e API](../README.md) e
[decisão sobre migrations](adr/0001-migrations-flyway.md).
