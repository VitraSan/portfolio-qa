# BUG-005: Consultas à lista esperam umas pelas outras

| Campo | Valor |
|---|---|
| Severidade | Alta |
| Prioridade | Média |
| Componente | Fechamento automático de requisições |
| Status | Corrigido, com teste de regressão |
| Origem | Defeito deste projeto, encontrado pelo [teste de carga](../../../teste-de-carga) depois de corrigir o [BUG-004](BUG-004-lista-sem-limite.md) |

## Descrição

Com muita gente na tela ao mesmo tempo, as consultas formavam fila e a espera passava de 10 segundos, mesmo sem nada para fechar.

## Passos para reproduzir

1. Subir o sistema.
2. Rodar `mvn -pl projetos/teste-de-carga gatling:test -Dperfil=estresse -Dpessoas=60 -Dhistorico=20000`.

**Resultado esperado:** 95% das respostas em até 300 ms.
**Resultado obtido:** 13.766 ms para listar.

## Causa raiz

Toda consulta à lista executa antes o fechamento automático, que travava **todas** as requisições pendentes (`SELECT ... FOR UPDATE`). A trava é necessária para duas rodadas não usarem a mesma entrega, mas valia também para requisições sem entrega nenhuma. Como só uma transação por vez segura a trava, as leituras viravam fila.

## Correção

Só são travadas as pendentes de produtos que têm entrega com sobra. As outras não podem ser fechadas naquela rodada.

**Depois:** 4 ms para listar, no mesmo teste.

**O que resta:** enquanto um produto tiver entrega com sobra, as consultas ainda disputam as pendentes dele. A solução completa seria fechar no registro da entrega, e não na consulta.

## Teste de regressão

- `RequisicoesApiTest`: `[BUG-005] consultar a lista não espera por requisição que ninguém pode fechar`
