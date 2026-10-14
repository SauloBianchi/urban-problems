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

## Categorias
As categorias deixaram de ser um enum e viram a tabela `categorias` (editável pela equipe em "Gerenciar categorias"). Na primeira execução são criadas as 6 originais: `BURACO`, `ILUMINACAO`, `SEMAFORO`, `DESCARTE_IRREGULAR`, `QUEDA_ARVORE`, `ALAGAMENTO`. O `Problema` guarda o **código** da categoria (texto) e a API continua recebendo/devolvendo `"categoria": "BURACO"`.

## Enums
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

## Testes automatizados

```
.\testar.bat        (Windows, baixa o Maven local se precisar)
mvn test           (com Maven instalado)
```

Ficam em `src/test/java` e usam um banco H2 em memória só para os testes (perfil `test`, administrador `admin@teste.com`), sem mexer em `./data`, e **capturam o código do 2FA em vez de enviar e-mail**.

| Classe | O que cobre |
|---|---|
| `RegrasDeNegocioTest` | RN1 (reabertura com justificativa), RN2 (limite de 3 em 24h), RN3 (prazo por prioridade), RN4 (atraso automático, inclusive ao buscar por id), registro sem "problema órfão", bloqueio de conta, exclusão de pessoa sem erro de chave estrangeira, apoio |
| `AutenticacaoTest` | Login por senha, 2FA por e-mail (código de uso único), mensagem igual para e-mail inexistente e senha errada, bloqueio após 5 tentativas, ativar/desativar o 2FA, logout |
| `ApiPermissoesTest` | Validação do cadastro, disponibilidade de e-mail/CPF, quem acessa o quê (munícipe x administrador), registro completo, categorias, comentários, fotos (confere o conteúdo real do arquivo), notificações, comunidade sem dados pessoais, estatísticas públicas |
| `CodigoEmailServiceTest` | Código de 6 dígitos e hash do código |

Não há testes automatizados das telas (JavaScript).

## Front-end (layout Stitch "Cidade Ativa")

As telas ficam em `src/main/resources/static/` e são servidas pela própria aplicação. Com a API no ar, abra **http://localhost:8080/**.

Dois perfis: **munícipe** (registra e acompanha as próprias ocorrências) e **equipe da prefeitura / administrador** (triagem e gestão de todas). Admin = e-mails em `app.admins` (`application.properties`); se vazio, o **primeiro cadastro** vira administrador.

| Tela | Quem | O que faz |
|---|---|---|
| Portal (`index.html`) | todos | Números reais da cidade (`GET /publico/estatisticas`), por categoria e como funciona |
| Cadastro / Login | todos | Senha + 2FA por e-mail, Google/GitHub (veja abaixo) |
| Nova ocorrência (`registro.html`) | munícipe | **Mapa real** (OpenStreetMap): mira no centro, busca de endereço, "usar minha localização" e endereço preenchido automaticamente |
| Confirmação (`sucesso.html`) | munícipe | Protocolo, categoria, local e prazo |
| Minhas solicitações | munícipe | Lista das suas ocorrências, busca/filtros e link para o detalhe; sem ocorrências, mostra uma mensagem na própria página (sem redirecionar) |
| Detalhe (`detalhe.html?id=`) | dono ou admin | Dados, mapa, prazo, **linha do tempo** (abertura, mudanças de status, RN4) e **comentários**; admin atualiza status/responsável |
| Painel de triagem (`painel.html`) | admin | Contadores, **mapa com pinos por status**, filtros, atribuir responsável e iniciar atendimento |
| Comunidade (`comunidade.html`) | todos | Ocorrências em aberto na cidade (mapa + lista, sem dados de quem registrou) e botão **Apoiar** ("eu também vejo esse problema") |
| Gerenciar pessoas (`pessoas.html`) | admin | Lista de cadastros, **bloquear** (por 1, 7, 30 ou 90 dias, a pessoa não abre novas solicitações) e excluir contas sem ocorrências |
| Gerenciar categorias (`categorias.html`) | admin | Criar, renomear, trocar o ícone, **ativar/desativar** e excluir categorias (só sem ocorrências). Os chips do registro e os filtros usam essa lista |
| Meu perfil | munícipe | Dados cadastrais (editar nome/telefone) e ativar/desativar o 2FA |

Também: **sino de notificações** no cabeçalho (nova solicitação, mudança de status, comentário, prazo vencido) e **fotos** nas ocorrências (até 3 ao registrar, até 5 por solicitação, JPG/PNG/WEBP de até 5 MB; só o dono e a equipe veem).

O mapa usa Leaflet e OpenStreetMap/Nominatim (precisa de internet). O centro inicial é `CENTRO_PADRAO` no topo da seção de mapa do `app.js`.

## Autenticação e segurança

- **Senha:** guardada com hash BCrypt (mínimo 8 caracteres). Sessão por cookie (Spring Security).
- **2FA por e-mail (ligado por padrão):** toda conta nova já nasce com a verificação ativa, inclusive no primeiro acesso logo após o cadastro (isso também confirma que o e-mail é da pessoa). Depois da senha, um código de 6 dígitos é enviado por e-mail (vale 10 min, uso único, só o hash fica na sessão; máx. 5 tentativas por código, 5 envios por login, 30 s entre envios). Em "Meu Perfil" dá para desativar (exige a senha) e reativar (confirmando um código).
- **Envio de e-mail (SMTP):** copie `mail.properties.example` para `mail.properties` (raiz do projeto), preencha e reinicie. **Sem esse arquivo o sistema roda em modo desenvolvimento: o código aparece no console do servidor** em vez de ser enviado.
- **Login social (Google/GitHub), opcional:** copie `oauth.properties.example` para `oauth.properties` (raiz do projeto), preencha as credenciais e reinicie. Os botões Google/GitHub aparecem sempre no login e no cadastro; sem credenciais, o clique avisa que falta configurar. E-mail já cadastrado entra direto; e-mail novo vai para o cadastro com nome e e-mail verificados, e só pede CPF e telefone (sem senha). O 2FA do app não é pedido no login social (o provedor faz a verificação).
- **Bloqueio:** 5 senhas erradas para o mesmo e-mail bloqueiam por 5 minutos (em memória).
- **API protegida:** só cadastro (`POST /pessoas`), login e as páginas estáticas são públicos. Para testar no Postman, faça `POST /auth/login` com `{"email","senha"}`; o Postman guarda o cookie da sessão.

| Método | Rota | Descrição |
|---|---|---|
| GET | /auth/disponibilidade?campo=email\|cpf&valor= | Se o e-mail/CPF já está cadastrado (selos do formulário; limitado a 120 consultas/min por IP) |
| POST | /auth/login | E-mail e senha; retorna `requer2fa` |
| POST | /auth/2fa/verify | Código recebido por e-mail (etapa 2 do login) |
| POST | /auth/2fa/reenviar | Reenvia o código da etapa 2 |
| GET | /auth/me | Pessoa logada (inclui `admin`) |
| POST | /auth/logout | Encerra a sessão |
| GET | /auth/config | Provedores sociais habilitados |
| GET | /auth/oauth/pendente | Login social aguardando cadastro (nome/e-mail verificados) |
| POST | /auth/oauth/cadastro | Conclui o cadastro de quem veio do Google/GitHub (CPF e telefone) |
| POST | /auth/2fa/ativar/enviar | Envia o código de ativação para o e-mail da conta |
| POST | /auth/2fa/ativar | Confirma o código e ativa o 2FA |
| POST | /auth/2fa/desativar | Desativa (exige a senha) |

## Dados e arquivos

O banco H2 agora é em **arquivo** (`./data/cidadeativa2`; o arquivo antigo `cidadeativa` não é mais usado e pode ser apagado): os dados continuam depois de reiniciar. As fotos ficam em `./uploads`. Para começar do zero, pare a aplicação e apague as pastas `data` e `uploads`. Para voltar ao banco em memória, troque `spring.datasource.url` no `application.properties` (há um comentário no arquivo). Não rode duas instâncias ao mesmo tempo (o arquivo do banco fica travado).

## Formulários (cadastro e login)

- Cada campo limita a quantidade de caracteres e só aceita o que é permitido: **CPF** e **telefone** só dígitos (com máscara `000.000.000-00` e `(00) 00000-0000`, telefone com 10 ou 11 dígitos), **nome** só letras, espaços, apóstrofo, ponto e hífen, **e-mail** sem espaços e sempre em minúsculas, **senha** de 8 a 72 caracteres.
- Os selos verde/vermelho só aparecem **depois que a pessoa para de digitar** (ou sai do campo). No cadastro, e-mail e CPF são consultados no servidor: "Disponível" (verde) ou "Indisponível" (vermelho). No login, o e-mail aparece como "Conta encontrada" ou "E-mail não cadastrado", e a senha errada aparece em vermelho.
- O CPF é conferido só pela quantidade de dígitos (não pelos dígitos verificadores).

## Permissões

- Munícipe: vê e comenta só as próprias solicitações; edita só a própria conta (`PUT /pessoas/me`).
- Administrador: `GET /solicitacoes`, `PATCH /solicitacoes/{id}/status`, `GET /pessoas`, `PUT/DELETE /problemas/{id}` e acesso a qualquer solicitação.
- Público: `GET /publico/estatisticas`, cadastro e login.
- Linha do tempo: `GET/POST /solicitacoes/{id}/atualizacoes` (dono ou admin).
- Fotos: `POST/GET /solicitacoes/{id}/anexos`, `GET /anexos/{id}` (dono ou admin; o servidor confere o conteúdo real do arquivo).
- Comunidade: `GET /comunidade`, `POST /solicitacoes/{id}/apoio` (alterna o apoio; não vale na própria ocorrência).
- Notificações: `GET /notificacoes`, `POST /notificacoes/lidas`, `POST /notificacoes/{id}/lida` (só as suas).
- Categorias: `GET /categorias` (aberto); `POST /categorias`, `PUT/DELETE /categorias/{id}` (admin). O código é gerado do nome e nunca muda.
- Registro: o munícipe usa `POST /solicitacoes/completo` (corpo igual ao de `POST /problemas`; cria problema e solicitação numa única transação). `POST /problemas` solto ficou só para administrador.
- Console do H2 (`/h2-console`): desligado por padrão (`spring.h2.console.enabled`); se ligado, só administrador acessa.
- Admin: `PATCH /pessoas/{id}/bloqueio` (`{"dias":7}`; 0 desbloqueia).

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
Console do H2 (desligado por padrão; ligue `spring.h2.console.enabled=true` e entre como administrador): `http://localhost:8080/h2-console`
(JDBC URL: `jdbc:h2:file:./data/cidadeativa2`, usuário `sa`, senha em branco).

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
