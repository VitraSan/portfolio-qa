# caca-ao-bug

Um jogo para quem testa software: **12 versões do mesmo sistema, cada uma com um defeito**. Você tem a especificação, preenche a tela e descobre a entrada que faz a versão errar.

![A versão 2 com o defeito encontrado: turno 1º no lugar de 2º](docs/jogo.png)

## Jogar

Requer Java 21 e Maven 3.9. Na raiz do repositório:

```bash
mvn -pl projetos/caca-ao-bug spring-boot:run    # http://localhost:3300
```

A regra é a de um apontamento de produção: turno, dia, duração, refugo e meta. Ao achar o defeito, o jogo mostra a diferença, a técnica de teste que leva até ele e um **relato pronto para copiar**. O progresso fica no navegador.

> Spoiler: os defeitos estão em `Defeito.java` e o gabarito em `casos-de-referencia.csv`. Jogue antes.

## Modo difícil: teste os seus testes

Escreva os casos num CSV e veja quantas versões eles pegam:

```text
nome;data;inicio;fim;boas;refugo;meta;turno;dia;minutos;refugo_pct;situacao;esperadas
um caso comum;2026-03-10;09:00;11:00;50;0;20;1;2026-03-10;120;0.0;OK;40
```

```bash
mvn -pl projetos/caca-ao-bug test -Dtest=JuizTest -Dcasos=C:/meus-casos.csv
# [pegou 0 de 12; versões que escaparam] ...
```

Uma lista boa passa inteira na versão correta e falha em cada versão com defeito. **Dá para pegar os 12 com 10 casos.** Para entrada que deve ser recusada, use `RECUSADO` no turno e deixe o resto vazio. A situação é `OK`, `ATENCAO` ou `PARAR`.

## Como funciona

- [`Regra`](src/main/java/io/github/vitrasan/caca/regra/Regra.java) é a versão correta, com um método por passo. Cada defeito herda dela e troca um passo só.
- A cada tentativa o servidor calcula nas duas versões. Se as respostas diferem, a entrada revelou o defeito: não há lista de respostas certas, qualquer caminho vale.
- É a ideia do **teste de mutação**, com defeitos escolhidos a dedo em vez de gerados.

## Testes

- **Regra (14):** a versão correta nas trocas de turno e nos limites de refugo. É ela que julga o jogador.
- **Juiz (3):** o gabarito pega os 12 defeitos, nenhum caso dele sobra, e os valores que já vêm na tela não entregam nada.
- **API (4) e navegador (2):** a resposta não vaza o defeito antes da hora; achar, copiar o relato e recarregar a página.
