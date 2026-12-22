# Etiquetas VIN · BDD com Gherkin

[![CI](https://github.com/VitraSan/portfolio-qa/actions/workflows/ci.yml/badge.svg)](https://github.com/VitraSan/portfolio-qa/actions/workflows/ci.yml)

Sistema de impressão de etiquetas veiculares por VIN especificado com **BDD**: as regras de negócio estão escritas em **Gherkin em português** e são executadas com **Cucumber-JVM**.

O diferencial é que **os mesmos 55 cenários rodam em duas camadas**:

| Camada | O que os passos fazem | Comando |
|---|---|---|
| `dominio` | chamam as regras de negócio direto, em memória | `mvn test -Dtest=DominioTest` |
| `api` | fazem requisições HTTP reais na API | `mvn test -Dtest=ApiTest` |

Os cenários não sabem qual camada estão testando: os passos falam com um *driver* (interface [`Driver`](src/test/java/io/github/vitrasan/etiquetas/passos/Driver.java)) e cada driver devolve a resposta no mesmo formato JSON. Se a regra estiver certa no domínio e a API devolver o status errado ou esquecer um campo, só o modo `api` quebra.

> **Origem:** inspirado em um sistema real de etiquetas autodestrutivas que mantenho no trabalho, originalmente em ColdFusion com Oracle. Aqui ele foi reescrito do zero em Java, com fabricantes, impressoras e dados fictícios, sem nenhum código ou informação da empresa.

## Exemplo de cenário

```gherkin
# language: pt
Funcionalidade: Impressão de etiquetas por VIN

  @smoke
  Cenário: Segunda impressão do mesmo VIN é bloqueada
    Dado que o VIN "9ZZBA11A0T0000001" já teve as etiquetas impressas
    Quando o usuário "operador" imprimir as etiquetas do VIN "9ZZBA11A0T0000001"
    Então a operação é recusada com o código "JA_IMPRESSO"
    E a mensagem contém "Use a reimpressão"
    E o saldo do estoque é de 396 etiquetas
```

## Regras de negócio

| Funcionalidade | Regras | Cenários |
|---|---|---|
| [Recebimento do MES](src/test/resources/features/01_recebimento_mes.feature) | fabricante pelo 4º caractere do VIN, VIN único, ano modelo válido | 6 |
| [Impressão](src/test/resources/features/02_impressao.feature) | 4 etiquetas por VIN, impressão única, impressora e margem por fabricante, validação do VIN | 16 |
| [Reimpressão](src/test/resources/features/03_reimpressao.feature) | só ADMIN, motivo com 10+ caracteres, reimpressão parcial, limite de 3 por VIN | 14 |
| [Liberação](src/test/resources/features/04_liberacao.feature) | só ESTOQUE, libera VIN impresso para nova impressão, não consome etiqueta | 7 |
| [Estoque](src/test/resources/features/05_estoque.feature) | saldo desde a última contagem, consumo por fabricante, alerta abaixo de 40 | 12 |

## Recursos de Gherkin usados

- **Contexto** (`Background`) para preparar usuários, estoque e veículos
- **Esquema do Cenário + Exemplos** para valores-limite (motivo com 9, 10 e 11 caracteres; estoque com 41, 40 e 39 etiquetas)
- **Tabelas de dados** para entrada (veículos do MES) e saída (etiquetas geradas, histórico, painel do estoque)
- **Tags** para fatiar a suíte: `@smoke` (7 cenários), `@regressao` e `@BUG-001`
- Relógio falso controlado pelo cenário (`Dado que hoje é "2026-10-09"`), sem depender da hora da máquina
- Passos de preparação (`Dado`) que falham com mensagem clara se o próprio setup der errado

## Documentação de QA

- [Plano de testes](docs/plano-de-testes.md)
- [Matriz de rastreabilidade](docs/matriz-rastreabilidade.md): cada regra ligada aos cenários que a cobrem
- [BUG-001](src/test/resources/features/02_impressao.feature): VIN com espaços ou minúsculas burlando o bloqueio de impressão dupla, coberto pelo cenário `@BUG-001`

## Como rodar

Requer Java 21 e Maven 3.9. Nesta pasta:

```bash
mvn test                                    # os 55 cenários nas duas camadas
mvn test -Dtest=DominioTest                 # só domínio
mvn test -Dtest=ApiTest                     # só API
mvn test -Dcucumber.filter.tags=@smoke      # só uma tag
mvn spring-boot:run                         # API em http://localhost:3000 com dados de exemplo
```

Os relatórios HTML ficam em `target/cucumber`, os JUnit em `target/surefire-reports` e a cobertura em `target/site/jacoco`. No CI, eles são publicados como artefato de cada execução.

## API

| Método | Rota | Perfil |
|---|---|---|
| POST | `/api/veiculos` | MES |
| GET | `/api/veiculos/:vin` · `/api/veiculos/:vin/historico` | livre |
| POST | `/api/impressoes` | qualquer usuário |
| POST | `/api/reimpressoes` | ADMIN |
| POST | `/api/liberacoes` | ESTOQUE |
| GET | `/api/estoque` | livre |
| POST | `/api/estoque/reset` | ESTOQUE |

O usuário vai no header `x-usuario`. Erros sempre voltam como `{ "codigo": "...", "mensagem": "..." }`.

```bash
curl -X POST http://localhost:3000/api/impressoes \
  -H "Content-Type: application/json" -H "x-usuario: operador" \
  -d '{"vin":"9ZZBA11A0T0000001"}'
```

## Estrutura

```
src/test/resources/features/   cenários em Gherkin (português)
src/test/java/.../etiquetas/
  DominioTest, ApiTest         uma suíte por camada
  passos/                      passos, estado de cada cenário e relógio falso
  camada/                      driver de domínio e driver HTTP
src/main/java/.../etiquetas/
  dominio/                     VIN, etiquetas, estoque e as regras (SistemaEtiquetas)
  web/                         API
docs/                          plano de testes e rastreabilidade
```

## Stack

Java 21 · Spring Boot 4 · Cucumber-JVM · Gherkin (pt) · JUnit Platform · REST Assured · JaCoCo · GitHub Actions

---

Feito por **Marcelo Rodrigues** · veja também [controle-quimicos](../controle-quimicos) e [monitor-integracao](../monitor-integracao)
