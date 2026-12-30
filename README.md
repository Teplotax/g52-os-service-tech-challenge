# g52-os-service-tech-challenge

OS Service do Tech Challenge (Grupo 52), um dos três microsserviços da Fase 4. Dono do cliente, do veículo e da ordem de serviço, e orquestrador da saga da OS.

A arquitetura completa, a saga e o contrato das mensagens estão em [`g52-app-tech-challenge/docs/arquitetura`](https://github.com/Teplotax/g52-app-tech-challenge/tree/main/docs/arquitetura).

## Visão geral

| Item | Detalhe |
|---|---|
| Aplicação | Java 21 e Spring Boot 4, em `app/` |
| Banco | RDS PostgreSQL da Fase 3, criado pelo `g52-infra-rds-tech-challenge`. O deploy lê as credenciais do secret `g52-rds-tech-challenge-<ambiente>/credentials`. |
| Fila de entrada | `g52-os-saga-replies-<ambiente>`, com DLQ e `maxReceiveCount` 5, criada pelo `g52-infra-sqs-tech-challenge` |
| Envia para | `g52-billing-commands`, `g52-execution-commands` e `g52-auth-clientes` |
| Kubernetes | Namespace `os` no cluster `eks-tech-challenge-<ambiente>`, exposto pelo ALB compartilhado (`group.order` 30) |
| Rotas no ALB | `/clientes`, `/veiculos`, `/marcas` e `/ordensDeServico`, além de `/os/info` |

## Rotas

Todas exigem o JWT da Lambda de autenticação. O token de cliente (CPF) só acessa as rotas marcadas, e só com os próprios dados; um registro de outro cliente responde 404.

| Rota | Cliente |
|---|---|
| `POST, GET /clientes`, `GET, PUT, DELETE /clientes/{id}`, `GET /clientes/{id}/veiculos` | |
| `GET /clientes/documento/{documento}` e `/clientes/documento/{documento}/veiculos` | Sim |
| `POST, GET /veiculos`, `GET, PUT, DELETE /veiculos/{id}`, `GET /veiculos/placa/{placa}` | |
| `GET /marcas` e `GET /marcas/{id}/modelos` | |
| `POST /ordensDeServico` | |
| `GET /ordensDeServico` (filtros `placa`, `documentoCliente`, `status`, `complexidade`, `dataInicio`, `dataFim`) e `GET /ordensDeServico/{id}` | Sim |
| `POST /ordensDeServico/{id}/cancelar` e `POST /ordensDeServico/{id}/entregar` | |
| `GET /ordensDeServico/{id}/saga` (estado, passo atual e histórico de comandos e respostas) | |

A OS nasce `RECEBIDA` e abre a saga, que pede o diagnóstico ao Execution Service. Os passos seguintes (diagnóstico, orçamento, execução e pagamento) chegam pela saga. O cliente paga com o serviço pronto, e a entrega só é aceita com a OS `PAGA`.

O cancelamento de uma OS com saga em andamento responde 202: a saga desfaz os passos já feitos e a OS só fica `CANCELADA` quando a última compensação é confirmada. Um segundo pedido enquanto isso responde 409. Com o serviço finalizado não há mais cancelamento, e o pedido responde 422.

## Banco e mensagens

- Schema `os` no RDS, criado pelo Flyway (`app/src/main/resources/db/migration`). O seed traz 16 marcas, 63 modelos e os clientes de exemplo da Fase 3. O catálogo do Execution Service usa os IDs dos modelos, então modelo novo entra nos dois.
- Toda criação, alteração ou remoção de cliente grava `ClienteAtualizado` ou `ClienteRemovido` na tabela `outbox`, na mesma transação. O `OutboxPublisher` envia para a fila `g52-auth-clientes-<ambiente>` e, se falhar, tenta de novo com espera dobrada até 5 minutos. A troca de documento publica a remoção do antigo antes da atualização.
- A abertura da OS cria a saga (tabelas `saga` e `saga_evento`) e grava o `IniciarDiagnostico` na outbox, na mesma transação, com o `sagaId` e o `correlationId` da requisição. O publicador envia para a fila do Execution Service.
- O `RespostaListener` lê a fila `g52-os-saga-replies-<ambiente>`. Cada resposta é tratada numa transação: registra o `messageId` em `mensagem_processada` (repetida é descartada), confere se combina com o passo atual da saga, muda o status da OS e grava o próximo comando na outbox. Resposta de outro passo ou de outra saga é ignorada. Uma resposta que chega antes da anterior (o SQS não garante ordem) ainda avança a saga.
- Uma resposta de falha (`OrcamentoRecusado`, `AquisicaoRecusada`) ou o cancelamento pela equipe leva a saga a `COMPENSANDO`. As compensações dos passos feitos saem uma por vez, em ordem inversa, e cada uma espera a confirmação antes da próxima. No fim, a saga fica `COMPENSADA` e a OS `CANCELADA`.
- Depois do serviço pronto a saga só anda para a frente. `CobrancaFalhou` repete o `CriarCobranca` depois de `SAGA_PRAZO_NOVA_COBRANCA`, pagamento vencido pede outra cobrança e `PagamentoRecusado` só entra no histórico, porque o link continua valendo.
- A entrega de uma OS paga envia `EmitirNotaFiscal` para o Billing.
- Um agendador verifica a cada minuto as sagas com prazo vencido, com `SKIP LOCKED` para duas réplicas não tratarem a mesma saga. Aprovação e aquisição vencidas iniciam a compensação. Uma compensação sem confirmação no prazo deixa a saga em `FALHA_COMPENSACAO`; se a confirmação chegar depois (redrive da DLQ), a saga continua de onde parou.
- Prazos em `SAGA_PRAZO_APROVACAO` (72h), `SAGA_PRAZO_AQUISICAO` (5d), `SAGA_PRAZO_PAGAMENTO` (24h), `SAGA_PRAZO_NOVA_COBRANCA` (10m) e `SAGA_PRAZO_COMPENSACAO` (30m). Em dev e hom o deploy usa 15 minutos para aprovação e aquisição e 10 para a compensação.
- Mensagens enviadas e processadas há mais de 7 dias são apagadas todo dia às 3h30.
- Cada mensagem leva os atributos `correlationId`, `sagaId` e `newrelic` (o trace, gravado na outbox), e os logs saem com `correlationId`, `sagaId` e `osId`. O `MonitorDlq` lê a cada minuto quantas mensagens há em cada DLQ e manda para o New Relic.
- O envelope e o catálogo de mensagens estão em `mensagens.md`, na documentação de arquitetura.

## Estrutura

| Pasta | Conteúdo |
|---|---|
| `app/` | Código, testes e Dockerfile (com o agente do New Relic) |
| `infra/` | Terraform do serviço: ECR e role IRSA, com permissão nas filas pelo nome. Um `terraform.tfvars` por ambiente em `infra/inventories` |
| `k8s/` | Namespace, service account, ConfigMap, Secret, Deployment, Service, Ingress e HPA |
| `.pipes.yml` | Configuração das pipelines e flag `destroy` de cada ambiente |

## Pipelines

Fluxo de branches igual ao dos outros repositórios do grupo: `feature/**`, `develop`, `release/*` e `main`.

| Workflow | Gatilho | O que faz |
|---|---|---|
| `1 - [FEAT] Build & PR` | Push em `feature/**` | Testes, cobertura, SonarCloud e PR para `develop` |
| `2 - [DEV] Build and Deploy` | Push em `develop` | Deploy em dev e PR para `release/vX.X.X` |
| `3 - [HOM] CI` | Push em `release/*` | Testes e cobertura, check do PR para `main` |
| `3 - [HOM] Deploy & Promote` | Merge do PR de `develop` em `release/*` | Deploy em hom e PR para `main` |
| `5 - [PROD] Deploy` | Push em `main` | Deploy em prod |

O deploy (`deploy.yml`) roda nesta ordem:

1. Testes com JaCoCo. O build falha com menos de 80% de cobertura de linhas ou de branches.
2. Análise no SonarCloud, com espera pelo quality gate (só na `main`, limite do plano gratuito).
3. Terraform do serviço.
4. Imagem no ECR, com a tag do commit.
5. Manifestos no EKS, com rollout e um teste em `/os/info` pelo ALB.

Com `destroy: true` no `.pipes.yml`, o mesmo fluxo remove os manifestos e depois a infraestrutura do serviço. O serviço precisa ser destruído antes do EKS, porque o Terraform consulta o cluster.

## Testes e cobertura

[![Quality gate](https://sonarcloud.io/api/project_badges/measure?project=Teplotax_g52-os-service-tech-challenge&metric=alert_status)](https://sonarcloud.io/summary/overall?id=Teplotax_g52-os-service-tech-challenge)
[![Cobertura](https://sonarcloud.io/api/project_badges/measure?project=Teplotax_g52-os-service-tech-challenge&metric=coverage)](https://sonarcloud.io/summary/overall?id=Teplotax_g52-os-service-tech-challenge)

| Testes | Linhas | Branches | Mínimo |
|---|---|---|---|
| 117 | 98,6% | 92,8% | 80% |

Medido com o JaCoCo em 29/12/2026. O número atual sai no resumo de cada execução do [CI](https://github.com/Teplotax/g52-os-service-tech-challenge/actions), com o relatório completo no artefato `jacoco`. Os badges são da última análise da `main`.

### BDD

O fluxo completo da OS está em [`ordem-de-servico.feature`](app/src/test/resources/bdd/ordem-de-servico.feature), com Cucumber em português:

- caminho feliz, da abertura à entrega;
- orçamento recusado;
- falta de peça, com a compra confirmada e com a compra recusada;
- cancelamento no meio do serviço, com a devolução do veículo;
- pagamento recusado e tentado de novo.

Os cenários usam a API e o orquestrador de verdade. Billing e Execution são simulados nas mensagens: o teste lê os comandos que a saga enviou e responde como eles. Rodam no `mvn verify`, e o relatório fica em `app/target/bdd.html` e no artefato `bdd` do CI.

## Configuração no GitHub

| Nome | Tipo | Onde | Uso |
|---|---|---|---|
| `AWS_ACCOUNT_ID` | Variável | Repositório | Role de deploy e bucket do state do Terraform |
| `SONAR_TOKEN` | Secret | Repositório | Análise no SonarCloud; sem ele a etapa é pulada com aviso |
| `NEW_RELIC_LICENSE_KEY` | Secret | Ambiente | Liga o agente do New Relic; sem ele o agente fica desligado |

## Rodando localmente

```bash
cd app
./mvnw verify
```

Só os cenários de BDD: `./mvnw test -Dtest=BddTest`.

Os testes usam H2 em modo PostgreSQL com as mesmas migrations, sem Docker. O relatório de cobertura fica em `app/target/site/jacoco/index.html`.

Para subir a aplicação é preciso um PostgreSQL (`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`). Sem a Lambda e sem o SQS:

```bash
AUTH_ENABLED=false OUTBOX_PUBLICAR=false SQS_CONSUMIR=false ./mvnw spring-boot:run
```

A aplicação sobe na porta 8080, e `GET /os/info` devolve o nome do serviço e o ambiente.

## Repositórios do projeto

| Repositório | Conteúdo |
|---|---|
| [g52-os-service-tech-challenge](https://github.com/Teplotax/g52-os-service-tech-challenge) | OS Service e orquestrador da saga |
| [g52-billing-service-tech-challenge](https://github.com/Teplotax/g52-billing-service-tech-challenge) | Billing Service |
| [g52-execution-service-tech-challenge](https://github.com/Teplotax/g52-execution-service-tech-challenge) | Execution Service |
| [g52-infra-eks-tech-challenge](https://github.com/Teplotax/g52-infra-eks-tech-challenge) | Cluster EKS e observabilidade |
| [g52-infra-rds-tech-challenge](https://github.com/Teplotax/g52-infra-rds-tech-challenge) | Banco do OS Service |
| [g52-infra-sqs-tech-challenge](https://github.com/Teplotax/g52-infra-sqs-tech-challenge) | Filas SQS e DLQs de todos os serviços |
| [g52-infra-gateway-tech-challenge](https://github.com/Teplotax/g52-infra-gateway-tech-challenge) | REST API do API Gateway |
| [g52-api-tech-challenge-v1-ext](https://github.com/Teplotax/g52-api-tech-challenge-v1-ext) | Contrato OpenAPI |
| [g52-lambda-tech-challenge](https://github.com/Teplotax/g52-lambda-tech-challenge) | Autenticação |
| [g52-app-tech-challenge](https://github.com/Teplotax/g52-app-tech-challenge) | Monolito da Fase 3 e documentação de arquitetura |
