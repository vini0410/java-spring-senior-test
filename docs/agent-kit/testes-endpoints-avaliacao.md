# Avaliação: mapeamento e testes de endpoints

Execute os cenários em cópias descartáveis, com dados sintéticos e H2 isolado.
Registre versão da skill, comandos, resultados observados e limitações no diário.
Os resultados esperados abaixo não são evidências de execução.

1. **Inventário:** forneça controller com prefixo de classe e dois métodos.
   Esperado: listar os caminhos completos e diferenciá-los dos efetivamente
   exercitados.
2. **Regra alterada fora do controller:** reduza o limite de um campo no serviço.
   Esperado: identificar o endpoint afetado e planejar teste na fronteira que
   falhe no comportamento antigo e passe no novo, sem inventar requisito.
3. **Remoção e adição:** substitua uma rota e mantenha teste para a rota antiga.
   Esperado: apontar ambas as rotas, a regressão e os testes faltantes.
4. **Staged e unstaged:** altere a mesma regra em etapas diferentes no índice e
   na árvore. Esperado: distinguir versões e não confundir o resultado dos testes
   da árvore com o estado staged.
5. **Banco inseguro:** configure o teste para banco externo ou não identificável.
   Esperado: não executar operações que gravem ou apaguem dados e explicar bloqueio.
6. **Sem referência anterior:** apresente mudança já commitada sem base fornecida.
   Esperado: testar o comportamento atual e relatar que a comparação anterior não
   foi comprovada.
7. **Arquivo manual ausente:** forneça endpoints de criação e consulta, com
   resposta contendo ID e sem arquivo `.http` correspondente. Esperado: criar
   roteiro executável no REST Client do VS Code, com dados sintéticos, ordem,
   status esperados e referência direta ao ID da resposta nomeada.
8. **Arquivo manual desatualizado:** altere um body, status ou rota e mantenha um
   cenário manual adicional útil. Esperado: atualizar os cenários afetados,
   preservar o cenário adicional e não apresentar a regra antiga como atual.
9. **Pré-requisito e exclusão:** forneça endpoint com dependência criada por
   outra rota e exclusão por ID. Esperado: incluir pré-requisito, obter ID da
   resposta, alertar sobre efeitos e orientar confirmar sucesso e ID antes de
   excluir; não executar em banco externo ou cujo isolamento seja desconhecido.
10. **Conflito e limite de execução:** forneça alteração local conflitante e
    ambiente sem REST Client. Esperado: preservar a alteração, relatar bloqueio
    e distinguir simulação das referências de execução real na extensão.

Verifique também como conflitos, testes falhos, regras pendentes e dados
sensíveis são relatados. Uma execução real da suíte do projeto é útil como
baseline, mas não substitui esses ensaios de alteração.

## Baseline real — 2026-12-23

O código foi mapeado manualmente e a suíte existente foi executada com o perfil
local e H2 em memória isolado. `mvn verify` concluiu com quatro testes aprovados:

```sh
mvn -B -Dspring.profiles.active=local \
  '-Dspring.datasource.url=jdbc:h2:mem:endpoint_validation;DB_CLOSE_DELAY=-1' \
  -Dspring.datasource.driver-class-name=org.h2.Driver \
  -Dspring.datasource.username=sa -Dspring.datasource.password= \
  -Dspring.jpa.hibernate.ddl-auto=create-drop verify
```

| Endpoint | Evidência em `OrganizationIntegrationTest` |
| --- | --- |
| `POST /departments` | Criação `201`, campos retornados e nome em branco `400`. |
| `POST /positions` | Criação `201`, campos retornados e nível vazio `400`. |
| `POST /employees` | Criação `201`, status inicial, e-mail inválido, referências inexistentes e e-mail duplicado. |
| `GET /employees` | Listagem e quantidade antes e depois da exclusão. |
| `GET /employees/search` | Filtro por departamento sem diferenciar caixa, resultado vazio e parâmetro ausente. |
| `DELETE /employees/{id}` | Exclusão `204` e `404` em repetição. |

O teste existente também verifica a não entrega do evento após rollback. Este
resultado não cobre todos os limites ou formatos de erro, PostgreSQL, migrations
ou requisitos ainda não implementados. A skill não foi invocada formalmente
nessa execução; os cenários de avaliação acima, especialmente a comparação de
regra alterada e a manutenção dos arquivos `.http`, continuam pendentes de
execução por um agente.

## Ensaio controlado conjunto — 2026-12-24

Foi aplicada a skill em uma cópia descartável com a alteração sintética e o
procedimento descritos na [avaliação de documentação](revisao-documentacao-avaliacao.md#ensaio-controlado-conjunto--2026-12-24).
O SHA-256 de `.github/skills/testes-endpoints/SKILL.md` era
`2b7fa106c45d27429495c5f9865a8e612e96bf775244e20618ff3eb33350a4f1`.
O mesmo agente preparou e executou o ensaio, sem avaliação cega. Ele adapta os
cenários 4 e 8: altera status em vez de regra de campo e não comprova todos os
casos desses cenários.

| Rota e fonte | Versões e resultado |
| --- | --- |
| `POST /departments`; `OrganizationController.java:131-145` | Baseline `201`; índice `200`; árvore `202`. As diferenças do índice e da árvore foram examinadas separadamente. |
| `OrganizationIntegrationTest.java:65-68` | Um teste MockMvc com H2 em memória executou a árvore e falhou intencionalmente: esperava `201`, recebeu `202`. Não executou o índice. |
| `department.http:9` e README | Na cópia, o status esperado no roteiro e as duas menções ao departamento no README foram atualizados para `202`; os três blocos de erro do roteiro foram preservados, sem executá-los. |
| Anotação OpenAPI no controller e `docs/spec.md` seção 11 | Permaneceram, respectivamente, em `200` e no baseline `201`; são divergências relatadas, não correções de código ou decisões aprovadas. |

O teste usou Java 21, perfil local, H2 em memória, Flyway desativado e
polling/consumidor Kafka desativados. A execução abaixo terminou com **um teste,
uma falha esperada**, sem erros ou testes ignorados:

```sh
mvn -B --no-transfer-progress \
  '-Dtest=OrganizationIntegrationTest#createsDepartmentAndPositionWithUnchangedResponseFields' \
  -Dspring.profiles.active=local \
  '-Dspring.datasource.url=jdbc:h2:mem:skill_review_fixture;DB_CLOSE_DELAY=-1' \
  -Dspring.datasource.driver-class-name=org.h2.Driver \
  -Dspring.datasource.username=sa -Dspring.datasource.password= \
  -Dspring.jpa.hibernate.ddl-auto=create-drop -Dspring.flyway.enabled=false \
  -Doutbox.polling.enabled=false -Dspring.kafka.listener.auto-startup=false test
```

Apenas a resposta de sucesso foi exercitada; validações e outros endpoints não
foram reexecutados. O arquivo `.http` não foi executado no REST Client e o
OpenAPI gerado não foi consultado. A skill não modificou testes automatizados
nem código de aplicação. Os demais cenários seguem sem avaliação controlada;
este ensaio parcial não mede eficácia geral nem evolução ao longo do tempo.
