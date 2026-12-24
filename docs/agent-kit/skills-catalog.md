# Catálogo de skills

| Skill | Estado | Motivo e alternativa |
| --- | --- | --- |
| [`revisao-documentacao`](../../.github/skills/revisao-documentacao/SKILL.md) | Criada; avaliação inicial limitada | Identificar impactos das mudanças Git e confrontar contratos, código e documentos; um checklist isolado ou comparação textual não interpreta o comportamento. Cenários em [avaliação](revisao-documentacao-avaliacao.md). |
| [`testes-endpoints`](../../.github/skills/testes-endpoints/SKILL.md) | Criada; avaliação inicial limitada | Mapear rotas, verificar regras com testes isolados e manter roteiros manuais `.http`; apenas executar a suíte não atualiza esses roteiros. Complementa a revisão documental sem confundir documentação com comportamento. Cenários em [avaliação](testes-endpoints-avaliacao.md). |
| `spec-and-adr` | Considerada; não criada | A preparação de decisões ainda não apresenta fluxo recorrente estabilizado. |
| `domain-modeling`, `hexagonal-feature` | Consideradas; não criadas | Aguardar o primeiro fluxo vertical e evidências antes de fixar práticas. |
| `persistence-migrations`, `async-outbox-audit` | Consideradas; não criadas | A primeira migration e a outbox local foram testadas, mas ainda não há experiência suficiente com evolução de schema e operação para consolidar procedimentos reutilizáveis em skills. |
| `verification`, `privacy-security` | Consideradas; não criadas | Avaliar recorte e necessidade em mudanças futuras; regras atuais continuam aplicáveis. |

A skill não executa uma revisão sozinha nem substitui testes e aprovação humana.
Evoluções exigem revisão e cenários reproduzíveis; registre evidências e limites em
[`AI_USAGE.md`](../../AI_USAGE.md).
