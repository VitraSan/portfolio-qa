# mini-teste

Harness de testes mínimo para ambientes sem framework (nasceu num sistema legado em CFML), aqui em Java puro.

A ideia central: **um harness só merece confiança se houver teste provando que ele falha quando deve.**
Por isso os testes deste projeto usam o JUnit como juiz independente e verificam que `igual()` reprova
`1` vs `"1"`, `1` vs `1L`, `0` vs `false`, `0.0` vs `-0.0`, `"ABC "` vs `"ABC"` e `"1º"` vs `"1°"`.

```java
Suite.Relatorio r = new Suite()
        .teste("soma", () -> Verifica.igual(2 + 2, 4))
        .teste("erro do banco", () -> Verifica.lanca(() -> consultar(), "ORA-00911"))
        .rodar();
System.out.println(r);
```

Quando falha, a mensagem aponta o caminho do valor diferente: `$.x[1].y: 2 ≠ 3`.
Limite conhecido e documentado em teste: um teste sem nenhuma verificação passa.

```bash
mvn -pl projetos/mini-teste test   # na raiz do repositório
```
