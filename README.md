# API de Registro e Gerenciamento de Problemas Urbanos

Trabalho Prático – 3° Trimestre

## Integrantes
- (preencher nome dos integrantes do grupo)

## Descrição do Tema

Sistema onde moradores registram problemas da cidade (buraco na rua, iluminação
quebrada, lixo acumulado, semáforo com problema, árvore caída, etc.) e acompanham
o tratamento dado a cada ocorrência.

### Entidades
- **Pessoa** (Entidade Base 2): morador que registra problemas e abre solicitações.
- **Problema** (Entidade Base 1): a ocorrência em si (categoria, localização, descrição, prioridade).
- **Solicitação** (Entidade Central): liga uma Pessoa a um Problema e acompanha o
  tratamento (status, prazo, responsável, resolução).

## Regras de Negócio (Camada de Serviço)

Todas implementadas em `SolicitacaoService`, nunca no Controller.

| # | Nome | Descrição |
|---|------|-----------|
| RN1 | Reabertura com justificativa | Uma solicitação com status `ENCERRADA` só pode voltar para `ABERTA` se vier acompanhada de uma justificativa (campo `justificativaReabertura`). Caso contrário, a API retorna 400. |
| RN2 | Limite de solicitações iguais | Uma pessoa não pode abrir mais de 3 solicitações para a mesma categoria/localização em menos de 24h — evita spam de registros duplicados pela mesma pessoa. |
| RN3 | Cálculo automático de prazo | O prazo da solicitação nunca é recebido via JSON: é calculado no backend a partir da prioridade do problema (ALTA = +2 dias, MEDIA = +5 dias, BAIXA = +10 dias). Prioridades mais altas geram prazos mais curtos. |
| RN4 | Atraso automático | Ao listar as solicitações, o sistema verifica quais passaram do prazo e ainda não foram encerradas, mudando seu status automaticamente para `ATRASADA`. |

> Ideias de extensão (não obrigatórias): agrupar problemas duplicados reportados
> na mesma região, e aplicar penalidade/bloqueio à pessoa em casos de abuso.

## Tecnologias
- Java 17
- Spring Boot 3.3 (Web, Data JPA, Validation, DevTools)
- H2 Database (em memória)
- Maven

## Como Executar

```bash
mvn spring-boot:run
```

A API sobe em `http://localhost:8080`.
Console do H2 disponível em `http://localhost:8080/h2-console`
(JDBC URL: `jdbc:h2:mem:problemasurbanosdb`, usuário `sa`, senha em branco).

## Endpoints

### Pessoa
| Verbo | Rota | Ação |
|---|---|---|
| POST | /pessoas | Cadastrar pessoa |
| GET | /pessoas | Listar todas |
| GET | /pessoas/{id} | Buscar por id |
| PUT | /pessoas/{id} | Atualizar |
| DELETE | /pessoas/{id} | Excluir (bloqueado se houver solicitação ativa) |

### Problema
| Verbo | Rota | Ação |
|---|---|---|
| POST | /problemas | Cadastrar problema |
| GET | /problemas | Listar todos |
| GET | /problemas/busca?localizacao={texto} | Buscar por localização (query method) |
| GET | /problemas/{id} | Buscar por id |
| PUT | /problemas/{id} | Atualizar |
| DELETE | /problemas/{id} | Excluir (bloqueado se estiver em uso) |

### Solicitação
| Verbo | Rota | Ação |
|---|---|---|
| POST | /solicitacoes | Registrar solicitação (JSON com `problemaId` e `pessoaId`) |
| GET | /solicitacoes | Listar todas (também atualiza status atrasados) |
| GET | /solicitacoes/{id} | Buscar por id |
| PATCH | /solicitacoes/{id}/status | Atualizar status (encerrar, reabrir com justificativa, etc.) |
| GET | /solicitacoes/pessoa/{pessoaId} | Listar solicitações de uma pessoa |
| GET | /solicitacoes/problema/{problemaId} | Listar solicitações de um problema |

## Exemplo de fluxo (Postman/Insomnia)

1. `POST /pessoas` — cadastra um morador.
2. `POST /problemas` — registra um buraco na rua com prioridade `ALTA`.
3. `POST /solicitacoes` — abre uma solicitação ligando pessoa + problema; o prazo
   é calculado automaticamente (RN3).
4. `PATCH /solicitacoes/{id}/status` com `{"status": "EM_ANDAMENTO", "responsavel": "Equipe de Obras"}`.
5. `PATCH /solicitacoes/{id}/status` com `{"status": "ENCERRADA", "resolucao": "Buraco tapado"}`.
6. Tentar reabrir sem justificativa → 400 (RN1). Reenviar com `justificativaReabertura` preenchido → sucesso.
