# BUG-004: A lista de requisições devolve o histórico inteiro

| Campo | Valor |
|---|---|
| Severidade | Alta |
| Prioridade | Alta |
| Componente | Consulta de requisições |
| Status | Corrigido, com teste de regressão |
| Origem | Defeito deste projeto, encontrado pelo [teste de carga](../../../teste-de-carga) |

## Descrição

`GET /api/requisicoes` devolvia todas as requisições já feitas. Com o banco vazio ninguém percebe; com o uso, cada abertura da tela fica mais pesada, até atrasar também quem só quer abrir uma requisição.

## Passos para reproduzir

1. Subir o sistema.
2. Rodar `mvn -pl projetos/teste-de-carga gatling:test -Dperfil=carga -Dhistorico=20000`.

**Resultado esperado:** 95% das respostas em até 300 ms.
**Resultado obtido:** 1.116 ms para listar e 949 ms para abrir requisição, com 6,2 MB por consulta.

## Causa raiz

A consulta não tinha limite. Os testes funcionais usavam no máximo duas requisições, então nenhum via o problema.

## Correção

- A lista traz as 100 mais novas. A página seguinte se pede com `?antes_de=<último id>`: diferente de "pule N linhas", não repete nem pula ninguém se uma requisição for aberta no meio do caminho.
- A tela ganhou o botão **Mostrar mais antigas**.

**Depois:** 13 ms para listar, 27 KB por consulta, no mesmo teste.

## Testes de regressão

- `RequisicoesApiTest`: `[BUG-004] a lista vem em páginas, sem repetir nem pular requisição`
- `TelaIT`: `[BUG-004] a tela mostra 100 requisições e traz as mais antigas quando pedido`
