# Portfólio de QA

[![CI](https://github.com/VitraSan/portfolio-qa/actions/workflows/ci.yml/badge.svg)](https://github.com/VitraSan/portfolio-qa/actions/workflows/ci.yml)

Projetos de teste inspirados em sistemas reais de chão de fábrica, refeitos do zero com dados fictícios.
Os projetos de desenvolvimento ficam no [portfolio-dev](https://github.com/VitraSan/portfolio-dev).

| Projeto | O que mostra | Ferramentas |
|---|---|---|
| [controle-quimicos](projetos/controle-quimicos) | Requisição de químicos com FEFO, validade e fechamento automático. Plano, casos de teste e 2 bugs documentados | Jest, Supertest, Playwright |
| [monitor-integracao](projetos/monitor-integracao) | API MES → ERP com contrato OpenAPI, testes de contrato e coleção Postman | Jest, Ajv, Newman |
| [etiquetas-vin-bdd](projetos/etiquetas-vin-bdd) | 55 cenários em Gherkin (português) rodando no domínio e na API, com matriz de rastreabilidade | Cucumber, Supertest |
| [mini-teste](projetos/mini-teste) | Harness mínimo, com testes que provam que ele falha quando deve | node:test |

## Documentação de QA

- [Catálogo de casos de borda](docs/qa/casos-de-borda.md): 18 defeitos, a causa e o teste que pega cada um
- [Modelo de bug report](docs/qa/modelo-bug-report.md), com exemplo preenchido
- [Plano de teste do painel de saúde](docs/qa/plano-de-teste-painel.md)

## Rodar

Cada projeto é independente. Requer Node 22.18 ou mais novo.

```bash
cd projetos/controle-quimicos   # ou outro projeto
npm ci                          # o mini-teste não tem dependências
npm test
```

O E2E do controle-quimicos roda com `npx playwright install chromium` e `npm run test:e2e`.
O README de cada projeto traz os detalhes. O CI roda todas as suítes a cada push.

## Licença

MIT
