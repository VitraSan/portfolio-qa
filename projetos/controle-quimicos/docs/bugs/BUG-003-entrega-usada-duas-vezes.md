# BUG-003: A mesma entrega fecha duas requisições em consultas seguidas

| Campo | Valor |
|---|---|
| Severidade | Alta |
| Prioridade | Alta |
| Componente | Fechamento automático de requisições |
| Status | Corrigido, com teste de regressão |
| Origem | Defeito deste projeto, encontrado ao portar a versão Node.js para Java (tag `versao-node`) |

## Descrição

Com duas requisições iguais abertas, uma única entrega acabava fechando as duas. A segunda aparecia como **ATENDIDA** sem material entregue, o mesmo efeito do [BUG-002](BUG-002-entrega-antiga-fecha-requisicao-nova.md) por outro caminho.

## Passos para reproduzir

1. Abrir duas requisições de 5 L do produto `QM-0001`.
2. Registrar no ERP uma entrega de 5 L do lote `L-DES-02` para `PRD`. A resposta traz `"fechadas": [1]`, como esperado.
3. Consultar a lista de requisições.

**Resultado esperado:** a requisição 1 fica ATENDIDA e a 2 continua PENDENTE.
**Resultado obtido:** as duas aparecem como ATENDIDAS.

## Causa raiz

A regra consumia cada entrega uma única vez, mas só **na memória, durante uma rodada**. O consumo não era gravado. Como toda consulta à lista roda o fechamento de novo, a rodada seguinte via a requisição 1 já fechada e a entrega inteira livre outra vez.

O teste unitário "uma mesma entrega não fecha duas requisições" passava, porque chamava a regra uma vez só. Faltava um teste que repetisse a operação com o estado gravado no banco.

## Correção

- A tabela `movimentacoes` ganhou a coluna `consumido`, com a quantidade da entrega que já fechou requisições.
- `FechamentoAutomatico` devolve, além da requisição fechada, quanto usou de cada entrega, e o serviço grava as duas coisas na mesma transação.
- Uma entrega maior que o pedido continua valendo, só pela sobra, para a próxima requisição.

## Testes de regressão

- `FechamentoAutomaticoTest`: `[BUG-003] informa o consumo e só usa o que sobrou da entrega`
- `RequisicoesApiTest`: `[BUG-003] entrega já usada não fecha outra requisição na consulta seguinte`

Tirando de propósito a gravação do consumo, o teste de API falha.
