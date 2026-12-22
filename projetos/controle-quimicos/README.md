# Controle de Químicos

[![CI](https://github.com/VitraSan/portfolio-qa/actions/workflows/ci.yml/badge.svg)](https://github.com/VitraSan/portfolio-qa/actions/workflows/ci.yml)

Sistema de requisição de produtos químicos para a linha de produção, com **regra FEFO**, **controle de validade** e **fechamento automático** a partir das movimentações do ERP. O foco do repositório é a **estratégia de testes**: unitários, de API e E2E, rodando no GitHub Actions.

> **Origem:** projeto inspirado em um sistema real que mantenho no trabalho, originalmente em ColdFusion + Oracle integrado ao ERP. Aqui ele foi reescrito do zero em Java, com dados fictícios e sem nenhum código ou informação da empresa. Os BUG-001 e BUG-002 foram encontrados no sistema original e reproduzidos aqui como testes de regressão; os outros são deste projeto.

![Tela do sistema](docs/tela.png)

## Regras de negócio

| Regra | Descrição |
|---|---|
| **FEFO** | Ao abrir uma requisição, o sistema sugere de quais lotes retirar, começando pelo que vence primeiro |
| **Validade** | Lote vencido não conta como saldo e nunca é sugerido. Lotes que vencem em até 30 dias aparecem destacados |
| **Saldo** | Requisição maior que o saldo válido é bloqueada, informando quanto falta |
| **Cancelamento** | Apenas requisições pendentes, com motivo obrigatório |
| **Fechamento automático** | A requisição vira ATENDIDA quando o ERP registra entregas do produto para a produção (`PRD`), feitas após a abertura, somando a quantidade pedida. Cada entrega é usada uma única vez |

## Testes

| Nível | Ferramenta | Qtd. | O que cobre |
|---|---|---|---|
| Unitário | JUnit + AssertJ | 32 | Regras puras: FEFO, validade (valor limite), fechamento automático e validações |
| API | Spring Boot Test + REST Assured | 24 | Status HTTP, persistência, entradas maliciosas e fluxo com o ERP simulado |
| E2E | Playwright | 9 | Jornadas na interface: abrir, validar, cancelar, fechar automaticamente, filtrar e ver as mais antigas |

Cobertura de código (unitários + API): **~98% das linhas** (JaCoCo).

**Destaques da abordagem:**

- **Relógio injetável:** a aplicação recebe um `Clock`, então os testes de validade e de fechamento não quebram com o passar do tempo.
- **Testes de regressão rastreáveis:** cada bug corrigido tem testes marcados com o ID (`[BUG-001]` a `[BUG-005]`).
- **Teste de mutação manual:** desfiz de propósito a correção de cada bug e confirmei que os testes de regressão falham.
- **Teste de carga:** feito à parte, em [teste-de-carga](../teste-de-carga). Achou o BUG-004 e o BUG-005.
- **Segurança básica:** consultas parametrizadas e escape de HTML na tela, verificados com uma entrada contendo SQL e `<script>`.

## Documentação de QA

- [Plano de testes](docs/plano-de-testes.md): escopo, estratégia, técnicas, critérios e riscos
- [Casos de teste](docs/casos-de-teste.md): 30 casos com prioridade e onde cada um está automatizado
- [BUG-001: fechamento automático não dispara](docs/bugs/BUG-001-fechamento-automatico-nao-dispara.md)
- [BUG-002: entrega antiga fecha requisição nova](docs/bugs/BUG-002-entrega-antiga-fecha-requisicao-nova.md)
- [BUG-003: a mesma entrega fecha duas requisições](docs/bugs/BUG-003-entrega-usada-duas-vezes.md)
- [BUG-004: a lista devolve o histórico inteiro](docs/bugs/BUG-004-lista-sem-limite.md)
- [BUG-005: consultas à lista em fila](docs/bugs/BUG-005-consultas-em-fila.md)

## Como rodar

Requer **Java 21** e **Maven 3.9**. O banco é um H2 em memória, sem nada para instalar. Na raiz do repositório:

```bash
mvn -pl projetos/controle-quimicos spring-boot:run   # http://localhost:3000

mvn -pl projetos/controle-quimicos test              # unitários + API; cobertura em target/site/jacoco
mvn -pl projetos/controle-quimicos verify -Pe2e      # também o E2E, com navegador
```

O E2E grava um trace de cada jornada em `target/traces`, que abre no Trace Viewer do Playwright.

## API

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/produtos` | Produtos, lotes, situação de validade e saldo disponível |
| GET | `/api/requisicoes?status=&antes_de=` | As 100 requisições mais novas, ou as anteriores ao id informado (executa o fechamento automático antes) |
| GET | `/api/requisicoes/:id` | Detalhe de uma requisição |
| POST | `/api/requisicoes` | Abre requisição e retorna a sugestão FEFO |
| POST | `/api/requisicoes/:id/cancelar` | Cancela com `{ "motivo": "..." }` |
| POST | `/api/erp/movimentacoes` | Simula uma transferência registrada no ERP |
| POST | `/api/auto-fechamento` | Executa o fechamento automático manualmente |

## Estrutura

```
src/main/java/.../quimicos/
  dominio/      regras de negócio puras (alvo principal dos testes unitários)
  Requisicoes   casos de uso, com transação
  Repositorio   todo o SQL (JdbcClient)
  web/          rotas e tratamento de erros
src/main/resources/
  schema.sql    tabelas
  static/       interface (HTML, CSS e JavaScript puro)
src/test/java/.../quimicos/
  dominio/      unitários
  web/          RequisicoesApiTest (API) e TelaIT (E2E)
docs/           plano de testes, casos de teste e relatórios de bug
```

## Stack

Java 21 · Spring Boot 4 · H2 · JUnit · REST Assured · Playwright · JaCoCo · GitHub Actions

---

Feito por [Marcelo Rodrigues](https://www.linkedin.com/in/marcelo-rodrigues-macedo-filho-b657432b1)
