# Evidência sanitizada: roteiros de endpoints

Este arquivo contém trechos selecionados, não uma exportação integral da
sessão. As citações abaixo e seus resultados constam do histórico da sessão e
das seções 17 a 19 de `AI_USAGE.md`; não contêm dados reais de colaboradores.

## Pedido inicial

> OK, agora, vamos criar um arquivo chamado employee.http e criar uns testes manuais, batendo em todos os endpoints ja criados dessa entidade

Foi criado `employee.http` com pré-requisitos para os quatro endpoints de
colaboradores. Dez requisições foram verificadas por script com H2 isolado; a
extensão REST Client não foi executada. A primeira versão exigia copiar IDs.

## Correção solicitada

> OK, as variaveis de ambiente dinamicas nao funcionam muito bem na extençao, entao, no caso de departmentId, position e employeeId, utilize o id da req.response.body.campo para pegar o valor

As requisições passaram a referenciar as respostas nomeadas. Um script simulou
as referências e os dez blocos passaram em H2 isolado; a extensão REST Client
continuou sem validação. Isso registra uma correção do fluxo, não prova que o
pedido inicial tenha sido um prompt falho reescrito.

## Evolução da skill

> Perfeito, adicione a skill de fazer os testes dos endpoints para criar/alterar esses arquivos .http tambem, assim apos rodar ela, eu consigo rodar os testes manuais sem esforço

A skill `testes-endpoints` passou a orientar a manutenção dos roteiros. Naquela
etapa os novos cenários de avaliação ainda não haviam sido executados; não há
alegação de eficácia da skill baseada apenas nesse registro.
