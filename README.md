# Portfólio de QA

[![CI](https://github.com/VitraSan/portfolio-qa/actions/workflows/ci.yml/badge.svg)](https://github.com/VitraSan/portfolio-qa/actions/workflows/ci.yml)

Projetos de teste inspirados em sistemas reais de chão de fábrica, refeitos do zero com dados fictícios.
Os projetos de desenvolvimento ficam no [portfolio-dev](https://github.com/VitraSan/portfolio-dev).

| Projeto | O que mostra | Ferramentas |
|---|---|---|
| [controle-quimicos](projetos/controle-quimicos) | Requisição de químicos com FEFO, validade e fechamento automático. Plano, casos de teste e 3 bugs documentados | JUnit, REST Assured, Playwright |
| [monitor-integracao](projetos/monitor-integracao) | API MES → ERP com contrato OpenAPI, testes de contrato e coleção Postman | JUnit, REST Assured, Newman |
| [etiquetas-vin-bdd](projetos/etiquetas-vin-bdd) | 55 cenários em Gherkin (português) rodando no domínio e na API, com matriz de rastreabilidade | Cucumber-JVM, REST Assured |
| [mini-teste](projetos/mini-teste) | Harness mínimo, com testes que provam que ele falha quando deve | Java puro, JUnit |

## Documentação de QA

- [Catálogo de casos de borda](docs/qa/casos-de-borda.md): 19 defeitos, a causa e o teste que pega cada um
- [Modelo de bug report](docs/qa/modelo-bug-report.md), com exemplo preenchido
- [Plano de teste do painel de saúde](docs/qa/plano-de-teste-painel.md)

## Rodar

Requer Java 21 e Maven 3.9. Os comandos partem da raiz do repositório.

```bash
mvn verify          # unitários, API, contrato e BDD de todos os projetos
mvn verify -Pe2e    # o mesmo, mais o E2E (na primeira vez o Playwright baixa o navegador)

mvn -pl projetos/controle-quimicos verify   # um projeto só
```

O README de cada projeto traz os detalhes. O CI roda todas as suítes a cada push.

A primeira versão destes projetos foi feita em Node.js e continua na tag [`versao-node`](https://github.com/VitraSan/portfolio-qa/tree/versao-node).

## Licença

MIT
