# API de Registro e Gerenciamento de Problemas Urbanos

Trabalho Prático – 3° Trimestre

## Integrantes
- (preencher nome dos integrantes do grupo)

## Descrição do Tema

Sistema onde moradores registram problemas da cidade (buraco na rua, iluminação
quebrada, lixo acumulado, semáforo com problema, árvore caída, etc.) e acompanham
o tratamento dado a cada ocorrência.

### Entidades
- **Pessoa** (Entidade Base 2): morador que registra problemas e abre solicitações (nome, e-mail, CPF, telefone).
- **Problema** (Entidade Base 1): a ocorrência em si (categoria, localização, complemento, coordenadas opcionais, descrição, prioridade).
- **Solicitação** (Entidade Central): liga uma Pessoa a um Problema e acompanha o
  tratamento (status, prazo, responsável, resolução).

## Regras de Negócio (Camada de Serviço)

Todas implementadas em `SolicitacaoService`, nunca no Controller.

| # | Nome | Descrição |
|---|------|-----------|
| RN1 | Reabertura com justificativa | Uma solicitação `ENCERRADA` só pode voltar para `ABERTA`, e somente com justificativa (campo `justificativaReabertura`). Qualquer outra mudança de status a partir de `ENCERRADA` retorna 400. Ao reabrir, o prazo é recalculado pela prioridade. |
| RN2 | Limite de solicitações iguais | Uma pessoa não pode abrir mais de 3 solicitações para a mesma categoria/localização em 24h (janela real, com data e hora de abertura) — evita spam de registros duplicados pela mesma pessoa. |
| RN3 | Cálculo automático de prazo | O prazo da solicitação nunca é recebido via JSON: é calculado no backend a partir da prioridade do problema (ALTA = +2 dias, MEDIA = +5 dias, BAIXA = +10 dias). Prioridades mais altas geram prazos mais curtos. |
| RN4 | Atraso automático | Em toda consulta de solicitações (listar todas, buscar por id, por pessoa, por problema ou por status), o sistema verifica quais passaram do prazo e ainda não foram encerradas, mudando seu status automaticamente para `ATRASADA`. |

> Ideias de extensão (não obrigatórias): agrupar problemas duplicados reportados
> na mesma região, e aplicar penalidade/bloqueio à pessoa em casos de abuso.

## Enums
- `CategoriaProblema`: `BURACO`, `ILUMINACAO`, `SEMAFORO`, `DESCARTE_IRREGULAR`, `QUEDA_ARVORE`, `ALAGAMENTO` (categorias da tela de registro do layout).
- `Prioridade`: `ALTA`, `MEDIA`, `BAIXA`.
- `StatusSolicitacao`: `ABERTA`, `EM_ANDAMENTO`, `ENCERRADA`, `ATRASADA`.

## Validações dos DTOs
| DTO | Campo | Regra |
|---|---|---|
| PessoaRequestDTO | nome | obrigatório, 3 a 120 caracteres |
| PessoaRequestDTO | email | obrigatório, formato válido, até 150 caracteres |
| PessoaRequestDTO | cpf | obrigatório, `000.000.000-00` ou 11 dígitos (salvo só com dígitos) |
| PessoaRequestDTO | telefone | obrigatório, `(00) 00000-0000` ou só dígitos (salvo só com dígitos) |
| ProblemaRequestDTO | categoria, prioridade | obrigatórias (enums) |
| ProblemaRequestDTO | localizacao | obrigatória, até 255 caracteres |
| ProblemaRequestDTO | descricao | obrigatória, 10 a 1000 caracteres |
| ProblemaRequestDTO | complemento | opcional, até 255 caracteres |
| ProblemaRequestDTO | latitude / longitude | opcionais, entre -90 e 90 / -180 e 180 |
| SolicitacaoRequestDTO | problemaId, pessoaId | obrigatórios e positivos |
| SolicitacaoStatusUpdateDTO | status | obrigatório |
| SolicitacaoStatusUpdateDTO | responsavel / resolucao / justificativaReabertura | opcionais, até 255 / 1000 / 500 caracteres |

Erros de validação, enum inválido e JSON mal formado retornam **400** (tratados no `GlobalExceptionHandler`).

## Como rodar

Precisa do **JDK 17 ou superior** (ex.: Temurin 21). Depois de instalar o JDK, feche e abra o terminal/VS Code.

- **VS Code:** instale o "Extension Pack for Java", abra a pasta que contém o `pom.xml` e clique em Run em cima do `main` de `ProblemasUrbanosApiApplication`.
- **Sem instalar o Maven:** no terminal, dentro da pasta do projeto, rode `.\rodar.bat` (baixa uma cópia local do Maven na primeira vez).
- **Com Maven instalado:** `mvn spring-boot:run`.

Depois abra http://localhost:8080/.

## Front-end (layout Stitch "Cidade Ativa")

As telas do layout estão em `src/main/resources/static/` e são servidas pela própria aplicação.
Com a API no ar, abra **http://localhost:8080/** (não precisa de Node nem de servidor separado).

| Tela | Arquivo | O que faz na API |
|---|---|---|
| Portal público | `index.html` | Entrada; leva para registrar ocorrência e painel |
| Cadastro | `cadastro.html` | `POST /pessoas` (com senha) e login automático |
| Login | `login.html` | `POST /auth/login` (+ `POST /auth/2fa/verify` se tiver 2FA) e botões Google/GitHub |
| Registro de ocorrência | `registro.html` | `POST /problemas` + `POST /solicitacoes` |
| Confirmação | `sucesso.html` | `GET /solicitacoes/{id}` (protocolo e prazo) |
| Minhas solicitações | `minhas-solicitacoes.html` | `GET /solicitacoes/pessoa/{id}` (estado vazio em `-vazio.html`) |
| Painel de triagem | `painel.html` | `GET /solicitacoes`, `PATCH /solicitacoes/{id}/status` |
| Detalhe e gestão | `detalhe.html?id=` | `GET /solicitacoes/{id}`, `PATCH .../status` (RN1 e demais regras valem aqui) |
| Meu perfil | `perfil.html` | `GET /pessoas/{id}`; cartão "Verificação em duas etapas" ativa/desativa o 2FA |

Telas do layout ainda não ligadas à API: monitoramento com mapa, notificações, gerenciar categorias e gerenciar pessoas.

## Autenticação e segurança

- **Senha:** guardada com hash BCrypt (mínimo 8 caracteres). Sessão por cookie (Spring Security).
- **2FA por e-mail (ligado por padrão):** toda conta nova já nasce com a verificação ativa, inclusive no primeiro acesso logo após o cadastro (isso também confirma que o e-mail é da pessoa). Depois da senha, um código de 6 dígitos é enviado por e-mail (vale 10 min, uso único, só o hash fica na sessão; máx. 5 tentativas por código, 5 envios por login, 30 s entre envios). Em "Meu Perfil" dá para desativar (exige a senha) e reativar (confirmando um código).
- **Envio de e-mail (SMTP):** copie `mail.properties.example` para `mail.properties` (raiz do projeto), preencha e reinicie. **Sem esse arquivo o sistema roda em modo desenvolvimento: o código aparece no console do servidor** em vez de ser enviado.
- **Login social (Google/GitHub), opcional:** copie `oauth.properties.example` para `oauth.properties` (raiz do projeto), preencha as credenciais e reinicie. Os botões Google/GitHub aparecem sempre no login e no cadastro; sem credenciais, o clique avisa que falta configurar. E-mail já cadastrado entra direto; e-mail novo vai para o cadastro com nome e e-mail verificados, e só pede CPF e telefone (sem senha). O 2FA do app não é pedido no login social (o provedor faz a verificação).
- **Bloqueio:** 5 senhas erradas para o mesmo e-mail bloqueiam por 5 minutos (em memória).
- **API protegida:** só cadastro (`POST /pessoas`), login e as páginas estáticas são públicos. Para testar no Postman, faça `POST /auth/login` com `{"email","senha"}`; o Postman guarda o cookie da sessão.

| Método | Rota | Descrição |
|---|---|---|
| POST | /auth/login | E-mail e senha; retorna `requer2fa` |
| POST | /auth/2fa/verify | Código recebido por e-mail (etapa 2 do login) |
| POST | /auth/2fa/reenviar | Reenvia o código da etapa 2 |
| GET | /auth/me | Pessoa logada |
| POST | /auth/logout | Encerra a sessão |
| GET | /auth/config | Provedores sociais habilitados |
| GET | /auth/oauth/pendente | Login social aguardando cadastro (nome/e-mail verificados) |
| POST | /auth/oauth/cadastro | Conclui o cadastro de quem veio do Google/GitHub (CPF e telefone) |
| POST | /auth/2fa/ativar/enviar | Envia o código de ativação para o e-mail da conta |
| POST | /auth/2fa/ativar | Confirma o código e ativa o 2FA |
| POST | /auth/2fa/desativar | Desativa (exige a senha) |

## Tecnologias
- Java 17
- Spring Boot 3.5 (Web, Data JPA, Validation, Security, OAuth2 Client, Mail, DevTools)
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
| GET | /problemas/categoria/{categoria} | Listar por categoria (ex.: BURACO) |
| GET | /problemas/prioridade/{prioridade} | Listar por prioridade (ALTA, MEDIA, BAIXA) |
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
| GET | /solicitacoes/status/{status} | Listar por status (ABERTA, EM_ANDAMENTO, ENCERRADA, ATRASADA) |

## Exemplo de fluxo (Postman/Insomnia)

1. `POST /pessoas` — cadastra um morador (`nome`, `email`, `cpf`, `telefone`).
2. `POST /problemas` — registra um problema (ex.: `categoria: "BURACO"`, prioridade `ALTA`).
3. `POST /solicitacoes` — abre uma solicitação ligando pessoa + problema; o prazo
   é calculado automaticamente (RN3).
4. `PATCH /solicitacoes/{id}/status` com `{"status": "EM_ANDAMENTO", "responsavel": "Equipe de Obras"}`.
5. `PATCH /solicitacoes/{id}/status` com `{"status": "ENCERRADA", "resolucao": "Buraco tapado"}`.
6. Tentar reabrir sem justificativa → 400 (RN1). Reenviar com `justificativaReabertura` preenchido → sucesso.
