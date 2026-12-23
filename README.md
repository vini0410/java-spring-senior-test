# Serviço de estrutura organizacional

Java 17, Spring Boot e JPA. Execute localmente com `mvn spring-boot:run`; o perfil
`local` é o padrão e usa H2 em memória (os dados são perdidos ao parar a aplicação).
Execute os testes com `mvn test`.

Para PostgreSQL, crie o banco e inicie com o perfil `prod`:

```sh
export SPRING_PROFILES_ACTIVE=prod
export DATABASE_URL=jdbc:postgresql://localhost:5432/organization
export DATABASE_USERNAME=organization
export SPRING_DATASOURCE_PASSWORD='<senha>'
mvn spring-boot:run
```

O perfil de produção usa `ddl-auto=update`; em produção real, gerencie a evolução
do esquema com migrações controladas.

## API

Todas as requisições POST usam JSON e retornam `201` com o objeto criado:

| Método e rota | Corpo |
| --- | --- |
| `POST /departments` | `{"name":"RH","costCenterCode":"100"}` |
| `POST /positions` | `{"title":"Analista","level":"Sênior"}` |
| `POST /employees` | `{"name":"Ana","email":"ana@example.com","departmentId":1,"positionId":1}` |

`GET /employees` lista colaboradores e `GET /employees/search?department=RH`
filtra pelo nome exato do departamento, sem distinguir maiúsculas de minúsculas.
O colaborador criado recebe `createdAt` e status `ACTIVE`. `DELETE /employees/{id}`
remove o colaborador e retorna `204`. Dados inválidos retornam `400`, referências ou
colaboradores inexistentes retornam `404` e e-mail duplicado retorna `409`.

Após o commit da criação, um `EmployeeCreatedEvent` é entregue assincronamente a
listeners Spring; o listener incluído registra o ID do colaborador. A entrega é
em memória, sem garantia de persistência ou nova tentativa após falhas. Outros
listeners podem ser adicionados sem alterar o serviço.