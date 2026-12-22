# teste-de-carga

Teste de carga do [controle de químicos](../controle-quimicos) com **Gatling em Java**. Achou dois defeitos que os 62 testes funcionais não viam.

![Relatório do Gatling do teste de estresse, depois das correções](docs/relatorio.png)

## O que ele encontrou

| Teste | Antes | Depois | Causa |
|---|---|---|---|
| **Carga:** 40 pessoas/s, 20 mil requisições no histórico | 1.116 ms · 6,2 MB por consulta | **13 ms · 27 KB** | [BUG-004](../controle-quimicos/docs/bugs/BUG-004-lista-sem-limite.md): a lista devolvia o histórico inteiro |
| **Estresse:** de 60 a 300 pessoas/s, mesmo histórico | 13.766 ms | **4 ms** | [BUG-005](../controle-quimicos/docs/bugs/BUG-005-consultas-em-fila.md): cada leitura travava todas as pendentes |

Tempos do 95º percentil (95% das respostas foram mais rápidas que isso) da lista de requisições. O "antes" do estresse já tem o BUG-004 corrigido. Uma medição de cada, com o gerador e o sistema no mesmo computador: valem como comparação, não como capacidade de um servidor.

## A lição

Com o banco vazio, o mesmo teste de carga **passava com folga**, em 9 ms. O defeito só apareceu quando a massa de dados ficou parecida com a de um sistema em uso. Por isso o teste cria o histórico antes de medir.

## Rodar

Requer Java 21 e Maven 3.9. Na raiz do repositório, com o sistema no ar em outro terminal:

```bash
mvn -pl projetos/controle-quimicos spring-boot:run                                     # terminal 1

mvn -pl projetos/teste-de-carga gatling:test                                           # fumaça: 5 s, só confere se funciona
mvn -pl projetos/teste-de-carga gatling:test -Dperfil=carga -Dhistorico=20000          # carga esperada
mvn -pl projetos/teste-de-carga gatling:test -Dperfil=estresse -Dpessoas=60 -Dhistorico=20000   # degraus até 5 vezes a base
```

O relatório em HTML fica em `target/gatling`. Reinicie o sistema entre medições: o banco é em memória, e o histórico se acumularia.

## Decisões

- **Chegada aberta.** Entram tantas pessoas por segundo, estejam as anteriores atendidas ou não. Com um número fixo de usuários, um sistema lento reduziria a própria carga e esconderia o problema.
- **Percentil, não média.** No primeiro teste com 20 mil requisições a média era de 399 ms, e houve quem esperasse 19 segundos.
- **O teste reprova sozinho.** Menos de 1% de erros e 95% das respostas em até 300 ms, senão o build falha. O CI roda a carga com o histórico a cada push.
- **Três quartos só consultam, um quarto abre requisição.** É uma suposição: num sistema real, a proporção viria do log de acesso.
