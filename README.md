# g52-os-service-tech-challenge

OS Service do Tech Challenge (Grupo 52), um dos três microsserviços da Fase 4. Dono do cliente, do veículo e da ordem de serviço, e orquestrador da saga da OS.

A arquitetura completa, a saga e o contrato das mensagens estão em [`g52-app-tech-challenge/docs/arquitetura`](https://github.com/Teplotax/g52-app-tech-challenge/tree/main/docs/arquitetura).

## Visão geral

| Item | Detalhe |
|---|---|
| Aplicação | Java 21 e Spring Boot 4, em `app/` |
| Banco | RDS PostgreSQL da Fase 3, criado pelo `g52-infra-rds-tech-challenge`. O deploy lê as credenciais do secret `g52-rds-tech-challenge-<ambiente>/credentials`. |
| Fila de entrada | `g52-os-saga-replies-<ambiente>`, com DLQ e `maxReceiveCount` 5 |
| Envia para | `g52-billing-commands`, `g52-execution-commands` e `g52-auth-clientes` |
| Kubernetes | Namespace `os` no cluster `eks-tech-challenge-<ambiente>`, exposto pelo ALB compartilhado (`group.order` 30) |
| Rotas no ALB | `/clientes`, `/veiculos`, `/marcas` e `/ordensDeServico`, além de `/os/info` |

## Estrutura

| Pasta | Conteúdo |
|---|---|
| `app/` | Código, testes e Dockerfile (com o agente do New Relic) |
| `infra/` | Terraform do serviço: ECR, role IRSA e fila de entrada com DLQ. Um `terraform.tfvars` por ambiente em `infra/inventories` |
| `k8s/` | Namespace, service account, ConfigMap, Secret, Deployment, Service, Ingress e HPA |
| `.pipes.yml` | Configuração das pipelines e flag `destroy` de cada ambiente |

## Pipelines

Fluxo de branches igual ao dos outros repositórios do grupo: `feature/**`, `develop`, `release/*` e `main`.

| Workflow | Gatilho | O que faz |
|---|---|---|
| `1 - [FEAT] Build & PR` | Push em `feature/**` | Testes, cobertura, SonarCloud e PR para `develop` |
| `2 - [DEV] Build and Deploy` | Push em `develop` | Deploy em dev e PR para `release/vX.X.X` |
| `3 - [HOM] Deploy & Promote` | Merge do PR de `develop` em `release/*` | Deploy em hom e PR para `main` |
| `5 - [PROD] Deploy` | Push em `main` | Deploy em prod |

O deploy (`deploy.yml`) roda nesta ordem:

1. Testes com JaCoCo. O build falha com menos de 80% de cobertura de linhas ou de branches.
2. Análise no SonarCloud, com espera pelo quality gate.
3. Terraform do serviço.
4. Imagem no ECR, com a tag do commit.
5. Manifestos no EKS, com rollout e um teste em `/os/info` pelo ALB.

Com `destroy: true` no `.pipes.yml`, o mesmo fluxo remove os manifestos e depois a infraestrutura do serviço. O serviço precisa ser destruído antes do EKS, porque o Terraform consulta o cluster.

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
./mvnw spring-boot:run
```

O relatório de cobertura fica em `app/target/site/jacoco/index.html`. A aplicação sobe na porta 8080, e `GET /os/info` devolve o nome do serviço e o ambiente.

## Repositórios do projeto

| Repositório | Conteúdo |
|---|---|
| [g52-os-service-tech-challenge](https://github.com/Teplotax/g52-os-service-tech-challenge) | OS Service e orquestrador da saga |
| [g52-billing-service-tech-challenge](https://github.com/Teplotax/g52-billing-service-tech-challenge) | Billing Service |
| [g52-execution-service-tech-challenge](https://github.com/Teplotax/g52-execution-service-tech-challenge) | Execution Service |
| [g52-infra-eks-tech-challenge](https://github.com/Teplotax/g52-infra-eks-tech-challenge) | Cluster EKS e observabilidade |
| [g52-infra-rds-tech-challenge](https://github.com/Teplotax/g52-infra-rds-tech-challenge) | Banco do OS Service |
| [g52-infra-gateway-tech-challenge](https://github.com/Teplotax/g52-infra-gateway-tech-challenge) | REST API do API Gateway |
| [g52-api-tech-challenge-v1-ext](https://github.com/Teplotax/g52-api-tech-challenge-v1-ext) | Contrato OpenAPI |
| [g52-lambda-tech-challenge](https://github.com/Teplotax/g52-lambda-tech-challenge) | Autenticação |
| [g52-app-tech-challenge](https://github.com/Teplotax/g52-app-tech-challenge) | Monolito da Fase 3 e documentação de arquitetura |
