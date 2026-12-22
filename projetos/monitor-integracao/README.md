# Monitor de Integração MES → ERP

[![CI](https://github.com/VitraSan/portfolio-qa/actions/workflows/ci.yml/badge.svg)](https://github.com/VitraSan/portfolio-qa/actions/workflows/ci.yml)

API REST que recebe os apontamentos de produção enviados pelo MES (sistema de chão de fábrica), mantém uma **fila de integração** e simula o processamento pelo ERP. O foco do repositório é **teste de API**:

- contrato **OpenAPI 3.1** documentado e servido com Swagger UI
- **testes de contrato** que falham se a resposta sair do documentado
- coleção **Postman** executada no CI com **Newman**

> **Origem:** projeto inspirado em um painel real de monitoramento de integração que mantenho no trabalho, originalmente em ColdFusion com Oracle e SQL Server. Aqui ele foi reescrito do zero em Java, com dados fictícios e sem nenhum código ou informação da empresa. O defeito documentado em `docs/bugs` foi encontrado no sistema original.

![Swagger UI](docs/swagger.png)

## Como funciona

```
MES ──POST /api/integracoes──▶ fila (PENDENTE) ──POST /processar──▶ INTEGRADO
                                                       │
                                                       └──▶ ERRO ──PATCH (correção)──▶ /reprocessar ──▶ PENDENTE
```

| Regra | Descrição |
|---|---|
| Validação na entrada | Ordem `OP000000`, VIN com 17 caracteres sem I/O/Q, data real e não futura, hora `HH:MM` ou `HHMM` |
| Idempotência | A mesma ordem + VIN não entra duas vezes (409) |
| Processamento | Custo zerado ou situação do veículo vazia geram ERRO; os motivos são acumulados |
| Correção | Só custo e situação podem ser corrigidos, e só antes de integrar |
| Reprocessamento | Apenas registros com ERRO voltam para a fila |
| Segurança | Endpoints de integração exigem `x-api-key` |

## Testes

| Camada | Ferramenta | Qtd. | O que cobre |
|---|---|---|---|
| Unitário | JUnit + AssertJ | 64 | VIN, datas, hora, validações, regras de processamento e o próprio verificador de contrato |
| API + contrato | Spring Boot Test + REST Assured | 37 | Fluxos HTTP; as respostas são validadas contra o `openapi.yaml` |
| Caixa-preta | Postman + Newman | 23 requisições / 88 asserções | A API rodando de verdade, em 5 pastas encadeadas |

Cobertura de código: **~98% das linhas** (JaCoCo).

**Destaques:**

- **Teste de contrato próprio:** `Contrato.conferir(resposta, "post", "/api/integracoes")` (em [`Contrato.java`](src/test/java/io/github/vitrasan/integracao/web/Contrato.java)) falha quando:
  - o status retornado não está documentado
  - falta um campo, o tipo está errado ou aparece um campo extra
- **Idempotência sob concorrência:** oito envios iguais ao mesmo tempo gravam um registro só.
- **Transições de estado:** os caminhos permitidos e os proibidos são testados (ex.: corrigir registro já integrado → 409).
- **Coleção independente de dados:** ordem e VIN únicos gerados em pré-request, ids encadeados por variáveis. Pode rodar várias vezes seguidas.
- **Validações globais na coleção:** toda requisição verifica tempo de resposta e `Content-Type`.
- **Mutação manual:** mudei um tipo na resposta e desfiz a correção do BUG-001 para confirmar que os testes pegam os dois.

## Documentação de QA

- [Plano de testes](docs/plano-de-testes.md)
- [Casos de teste](docs/casos-de-teste.md): 34 casos com prioridade e camada de automação
- [BUG-001: hora da última integração exibida como "19::2"](docs/bugs/BUG-001-hora-exibida-como-19--2.md)

## Como rodar

Requer **Java 21** e **Maven 3.9**. O banco é um H2 em memória. Na raiz do repositório:

```bash
mvn -pl projetos/monitor-integracao spring-boot:run   # API em http://localhost:3000 e Swagger em /docs
mvn -pl projetos/monitor-integracao test              # unitários + API + contrato; cobertura em target/site/jacoco
```

Com a API rodando, a coleção Postman roda pelo Newman (requer Node.js), nesta pasta:

```bash
npx newman@6.2.1 run postman/monitor-integracao.postman_collection.json -e postman/local.postman_environment.json
```

A chave e a porta mudam pelas variáveis de ambiente `API_KEY` e `PORT`.

Para usar no Postman: importe `postman/monitor-integracao.postman_collection.json` e o ambiente `postman/local.postman_environment.json`.

## Exemplo

```bash
curl -X POST http://localhost:3000/api/integracoes \
  -H "Content-Type: application/json" -H "x-api-key: chave-dev" \
  -d '{"ordem":"OP000123","vin":"9BWZZZ377VT004251","modelo":"SUV-M","quantidade":1,
       "custo":85230.5,"situacao_veiculo":"PRODUZIDO","data_producao":"2026-03-10","hora_producao":"1925"}'
```

## Estrutura

```
src/main/java/.../integracao/
  dominio/        regras de negócio puras
  Integracoes     casos de uso, com transação
  Fila            todo o SQL (JdbcClient)
  web/            rotas, chave de API e tratamento de erros
src/main/resources/
  static/openapi.yaml   contrato da API (fonte da verdade da documentação e dos testes de contrato)
  static/docs/          Swagger UI
src/test/java/.../integracao/
  dominio/        unitários
  web/            API, com o verificador Contrato
postman/          coleção e ambiente
scripts/          gerador da coleção Postman
docs/             plano de testes, casos de teste e relatório de bug
```

## Stack

Java 21 · Spring Boot 4 · H2 · OpenAPI 3.1 · Swagger UI · JUnit · REST Assured · JSON Schema Validator · Postman · Newman · GitHub Actions

---

Feito por [Marcelo Rodrigues](https://www.linkedin.com/in/marcelo-rodrigues-macedo-filho-b657432b1) · veja também [controle-quimicos](../controle-quimicos)
