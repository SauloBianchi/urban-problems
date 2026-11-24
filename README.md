# Cidade Ativa – API de Registro e Gerenciamento de Problemas Urbanos

Trabalho Prático – 3° Trimestre (Spring Boot).

## Integrantes
- Ernesto
- Gabriel S.
- Saulo

## Descrição do Tema

Sistema onde moradores registram problemas da cidade (buraco na rua, iluminação queimada, lixo acumulado,
semáforo com defeito, árvore caída, alagamento) e acompanham o tratamento dado a cada ocorrência. A equipe da
prefeitura recebe, atribui um responsável e encerra as ocorrências.

### Núcleo do trabalho

O que o enunciado avalia está em três entidades e quatro regras de negócio: **Problema** (entidade base 1, com `codigo` único), **Pessoa** (entidade base 2, com e-mail e CPF únicos) e **Solicitação** (entidade central, que liga as duas), com as regras RN1 a RN4 da próxima seção. Tudo o mais (login, equipes, obras, mapa, dashboard etc.) é expansão sobre esse núcleo.

### Entidades
- **Pessoa** (Entidade Base 2): morador ou integrante da equipe (nome, e-mail único, CPF único, telefone, data de cadastro gerada automaticamente, bloqueio temporário).
- **Problema** (Entidade Base 1): a ocorrência em si (**código único**, categoria, localização, complemento, coordenadas opcionais, descrição, prioridade).
- **Solicitação** (Entidade Central): liga uma Pessoa a um Problema (`@ManyToOne` para os dois) e acompanha o tratamento (status, prazo, responsável, resolução).

Também existem entidades de apoio: `Categoria` (editável pela equipe), `Atualizacao` (linha do tempo e comentários), `Anexo` (fotos), `Apoio` (comunidade) e `Notificacao`.

### Estrutura de pacotes
`controller` (só HTTP) · `service` (regras de negócio) · `repository` (Spring Data JPA) · `entity` · `dto` · `exception` (`@RestControllerAdvice`) · `security`.

## Regras de Negócio (Camada de Serviço)

Todas ficam em `SolicitacaoService`, nunca no Controller.

| # | Nome | Descrição |
|---|------|-----------|
| RN1 | Reabertura com justificativa | Uma solicitação `ENCERRADA` só pode voltar para `ABERTA`, e somente com justificativa (`justificativaReabertura`). Ao reabrir, o prazo é recalculado. |
| RN2 | Limite de solicitações iguais | Uma pessoa não pode abrir mais de 3 solicitações para a mesma categoria e localização em 24 horas (janela real de tempo). |
| RN3 | Cálculo automático de prazo | O prazo nunca vem no JSON: é calculado no backend pela prioridade do problema (`ALTA` = 2 dias, `MEDIA` = 5, `BAIXA` = 10). |
| RN4 | Atraso automático | Solicitações com prazo vencido e ainda não encerradas viram `ATRASADA`, com registro na linha do tempo e notificação à pessoa e à equipe. A regra roda a cada consulta autenticada **e** numa tarefa agendada (`AtrasoScheduler`, a cada 5 min, configurável em `app.atraso.intervalo-ms`). O endpoint público de estatísticas é somente leitura. |

Além disso: conta **bloqueada** pela equipe (1, 7, 30 ou 90 dias) não abre novas solicitações, e o registro é atômico (se uma regra falhar, nada é gravado).

### Campo único do Problema
`POST /problemas` aceita um `codigo` opcional (3 a 30 caracteres: letras, números e hífen; guardado em maiúsculas). Se vier repetido, a API responde **400**. Se não vier, o sistema gera um (`PRB-XXXXXX`). Solicitações abertas pela tela também recebem código automático.

## Categorias
Tabela `categorias`, editável pela equipe. Na primeira execução são criadas 6: Asfalto/Buraco, Iluminação Pública, Semáforo/Sinalização, Descarte Irregular, Queda de Árvore, Alagamento/Bueiro.

## Enums
- `Prioridade`: `ALTA`, `MEDIA`, `BAIXA`.
- `StatusSolicitacao`: `ABERTA`, `EM_ANDAMENTO`, `ENCERRADA`, `ATRASADA` (mapeado com `@Enumerated(EnumType.STRING)`).

## Validações dos DTOs
| DTO | Campo | Regra |
|---|---|---|
| PessoaRequestDTO | nome | obrigatório, 3 a 120 caracteres |
| PessoaRequestDTO | email | obrigatório, formato válido, até 150 caracteres, único |
| PessoaRequestDTO | cpf | obrigatório, `000.000.000-00` ou 11 dígitos (salvo só com dígitos), único |
| PessoaRequestDTO | telefone | obrigatório, `(00) 00000-0000` ou só dígitos |
| ProblemaRequestDTO | codigo | opcional, 3 a 30 caracteres (`A-Z`, `0-9`, `-`), único |
| ProblemaRequestDTO | categoria, prioridade | obrigatórias |
| ProblemaRequestDTO | localizacao | obrigatória, até 255 caracteres |
| ProblemaRequestDTO | descricao | obrigatória, 10 a 1000 caracteres |
| ProblemaRequestDTO | complemento | opcional, até 255 caracteres |
| ProblemaRequestDTO | latitude / longitude | opcionais, entre -90 e 90 / -180 e 180 |
| SolicitacaoStatusUpdateDTO | status | obrigatório |
| SolicitacaoStatusUpdateDTO | responsavel / resolucao / justificativaReabertura | opcionais, até 255 / 1000 / 500 caracteres |

Erros de validação, enum inválido, JSON mal formado e regra de negócio violada retornam **400**; recurso inexistente, **404** (tratados no `GlobalExceptionHandler`).

## Como rodar

**O que é preciso ter:** o **Java (JDK) 17 ou mais novo** (o Temurin 21 serve) e internet na primeira execução, para baixar o Maven e as bibliotecas. **Não precisa instalar Maven nem banco de dados**: o projeto traz o Maven Wrapper (`mvnw`) e o banco H2 roda dentro da própria aplicação. Para conferir o Java, abra um terminal e rode `java -version`.

### Passo a passo (terminal)

1. **Baixe o projeto** (no GitHub: **Code → Download ZIP**) e extraia, de preferência numa pasta **sem espaços no caminho** (por exemplo `C:\projetos\urban-problems`).
2. **Abra o terminal dentro da pasta que tem o `pom.xml`.** No Windows: abra a pasta no Explorador de Arquivos, clique na barra de endereço, digite `powershell` e aperte Enter.
3. **Suba a aplicação:**

   | Sistema | Comando |
   |---|---|
   | Windows (PowerShell) | `.\mvnw.cmd spring-boot:run` |
   | Windows (CMD) | `mvnw.cmd spring-boot:run` |
   | Linux / macOS | `./mvnw spring-boot:run` (se der *permission denied*: `sh mvnw spring-boot:run`) |

   A primeira vez demora alguns minutos, porque baixa o Maven e as bibliotecas. As próximas são rápidas.
4. **Espere aparecer** `Started ProblemasUrbanosApiApplication` e abra **http://localhost:8080/** no navegador.
5. **Entre com uma conta de exemplo** (a senha de todas é `Demo@1234`): `admin@cidadeativa.com` (equipe da prefeitura) ou `maria@exemplo.com` (munícipe). A tabela completa das contas e um roteiro do que testar estão em *Dados de demonstração* e em *Como testar rapidamente*, mais abaixo.
6. **Para parar**, volte ao terminal e aperte `Ctrl + C`.

### Outros comandos úteis

| O que fazer | Windows (PowerShell) | Linux / macOS |
|---|---|---|
| Rodar os testes automáticos (274, cerca de 1 minuto) | `.\mvnw.cmd clean test` | `./mvnw clean test` |
| Gerar o `.jar` (roda os testes antes) | `.\mvnw.cmd clean package` | `./mvnw clean package` |
| Rodar o `.jar` gerado | `java -jar target\problemas-urbanos-api-0.0.1-SNAPSHOT.jar` | `java -jar target/problemas-urbanos-api-0.0.1-SNAPSHOT.jar` |

Quem já tem o Maven instalado pode trocar `mvnw` por `mvn` em qualquer um desses comandos.

### Pela IDE (alternativa)

- **VS Code** (com o *Extension Pack for Java*): abra a pasta do projeto (a que tem o `pom.xml`), espere o Java terminar de carregar, abra `ProblemasUrbanosApiApplication.java` e clique em **Run** acima do `main`.
- **IntelliJ / Eclipse / STS:** importe como projeto Maven e rode `ProblemasUrbanosApiApplication`.

### Problemas comuns

- **`java não é reconhecido` ou erro de `JAVA_HOME`:** instale o JDK 17 ou mais novo (por exemplo, o Temurin, em adoptium.net), feche o terminal, abra outro e confira com `java -version`.
- **`Port 8080 was already in use`:** já existe algo usando a porta 8080, geralmente outra execução do próprio projeto. Feche-a (ou aperte `Ctrl + C` no terminal dela) e rode de novo.
- **No Windows, erro com o caminho da pasta** (por exemplo `'C:\Users\Nome' não é reconhecido...` ou `Cannot start maven from wrapper`): pode acontecer na primeira execução quando o nome da pasta do usuário ou do projeto tem espaço. Rode o comando de novo; se continuar, mova o projeto para uma pasta sem espaços (por exemplo `C:\projetos`) ou rode pela IDE.
- **Primeira execução sem internet:** o Maven Wrapper precisa baixar o Maven e as bibliotecas, então conecte-se e tente de novo.
- **Avisos no console como `Login social DESATIVADO` ou sobre o envio de e-mail:** são normais. O login com Google/GitHub e o e-mail são opcionais e só funcionam com os arquivos `oauth.properties` e `mail.properties`. Sem eles, o login por e-mail e senha funciona normalmente.

### Banco de dados (criado e preenchido sozinho)
Não existe passo manual de banco: ao subir, o Hibernate cria as tabelas (`ddl-auto=update`) e o sistema carrega as categorias e os dados de demonstração.

- **Padrão: H2 em memória** (`jdbc:h2:mem:cidadeativa`). Os dados zeram a cada execução, e o seed (abaixo) recria tudo.
- **Guardar em arquivo:** ative o perfil `arquivo`. Na IDE, adicione o argumento de VM `-Dspring.profiles.active=arquivo` (ou o `mvn spring-boot:run -Dspring-boot.run.profiles=arquivo`). O banco fica em `./data/`.
- **Console do H2:** http://localhost:8080/h2-console, JDBC URL `jdbc:h2:mem:cidadeativa`, usuário `sa`, senha em branco. Só abre para quem estiver logado como **administrador**.
- As fotos ficam em `./uploads`.

### Dados de demonstração (seed)
Na primeira execução com o banco vazio, o `DadosDemoSeeder` cria **5 pessoas e 10 ocorrências** em estados variados (aberta, em andamento, atrasada, encerrada), com comentários, apoios, notificações e uma conta bloqueada. Tudo passa pelos Services, então prazo e regras RN1 a RN4 valem também para os dados de exemplo.

**Seed de volume extra** (`DadosDemoVolumeSeeder`): cria **60 ocorrências adicionais** (padrão, controlado por `app.seed.volume.ocorrencias`) espalhadas nos últimos 6 meses, com 6 moradores extras, 6 bairros e 4 equipes, variando categorias, prioridades, coordenadas, status coerentes, apoios, avaliações e 3 avisos públicos. É idempotente, determinístico (Random(42)) e robusto (try/catch por item). Desligue com `app.seed.volume.ocorrencias=0`.

**Seed completo** (`DadosDemoCompletoSeeder`): preenche as telas que ficariam vazias, para a apresentação ter exemplo em todo o menu: **7 secretarias, 8 funcionários (vinculados às equipes), 20 equipamentos, 10 obras (duas em cada status, com atualizações), 18 atividades de programação, 24 elementos de infraestrutura com 24 intervenções, 14 vistorias (em todos os resultados, com providências), 30 lançamentos de materiais, detalhes de até 24 ocorrências, 12 avisos (rascunho, agendado, vigente e encerrado) e 10 documentos em PDF**. Tudo passa pelos Services; cada módulo só cria se estiver vazio (rodar duas vezes não duplica), e uma falha em um módulo não impede os outros. Os funcionários entram com a senha `Demo@1234` (e-mails `nome.sobrenome@prefeitura.exemplo.com`). Desligue só este seed com `app.seed.completo=false`.

| Conta | E-mail | Perfil |
|---|---|---|
| Carla Menezes | `admin@cidadeativa.com` | **Equipe da prefeitura (administradora)** |
| Maria Souza | `maria@exemplo.com` | Munícipe (tem 3 ocorrências) |
| João Lima | `joao@exemplo.com` | Munícipe |
| Ana Costa | `ana@exemplo.com` | Munícipe |
| Carlos Pereira | `carlos@exemplo.com` | Munícipe com a conta **bloqueada** por 30 dias |

A senha de todas é **`Demo@1234`** e elas entram **só com a senha** (sem o código por e-mail). Qualquer pessoa que se cadastrar depois é munícipe.

Opções em `application.properties`: `app.seed.ativo=false` desliga o seed; `app.seed.senha` troca a senha; `app.seed.latitude` e `app.seed.longitude` definem o centro dos pinos de exemplo no mapa (troque pelas coordenadas da sua cidade e ajuste `MAPA.centro` no `core.js`). Se o banco já tiver pessoas (perfil `arquivo`), o seed não altera nada.

## Como testar rapidamente (para quem corrige)

1. Rode o projeto e abra http://localhost:8080/.
2. Entre como **equipe** (`admin@cidadeativa.com` / `Demo@1234`): veja **Visão geral**, **Ocorrências**, **Pessoas**, **Categorias** e **Relatórios**, atribua um responsável e encerre uma ocorrência.
3. Entre como **morador** (`maria@exemplo.com` / `Demo@1234`): veja **Minhas ocorrências**, a **Comunidade** e registre uma **Nova ocorrência**.
4. Para testar o 2FA, ative-o em **Meu perfil**: no próximo login o código de 6 dígitos aparece **no console da IDE** (sem o arquivo `mail.properties` o e-mail não é enviado).
5. Para ver as tabelas, entre como administrador e abra `/h2-console`.

### No Postman/Insomnia
**Collection pronta:** importe `postman/Cidade_Ativa.postman_collection.json` (Postman ou Insomnia). Ela tem 86 requisições em 12 pastas, na ordem de uso, com os casos de sucesso e de erro (400, 401, 404), as regras RN1 a RN4 e testes automáticos em cada pedido. Suba a aplicação (`.\mvnw.cmd spring-boot:run` no Windows ou `./mvnw spring-boot:run` no Linux/macOS) e rode a pasta **00 · Autenticação** primeiro (a sessão fica no cookie); depois use **Run collection** para executar tudo. As variáveis (`baseUrl`, `adminEmail`, `senha`) ficam na própria collection.

A API é protegida por sessão. Fluxo mínimo, passo a passo:

1. `POST /auth/login` com `{"email":"admin@cidadeativa.com","senha":"Demo@1234"}` (o Postman guarda o cookie da sessão). Para criar uma conta nova: `POST /pessoas` com `nome`, `email`, `cpf`, `telefone` e `senha`.
2. `GET /solicitacoes` (equipe) lista as 10 ocorrências de exemplo; `GET /problemas/busca?localizacao=Flores` usa o query method.
3. Como morador, `POST /solicitacoes/completo` abre uma ocorrência nova (o prazo é calculado sozinho, RN3). Como administrador, `POST /problemas` e depois `POST /solicitacoes` com `{"problemaId":1,"pessoaId":2}` fazem o mesmo em dois passos.
4. `PATCH /solicitacoes/{id}/status` com `{"status":"ENCERRADA","resolucao":"Buraco tapado"}`. Tentar reabrir sem justificativa responde 400 (RN1); com `justificativaReabertura` funciona.
5. Se a conta tiver 2FA ativo, `POST /auth/login` responde `"requer2fa": true`: pegue o código no console e envie `POST /auth/2fa/verify` com `{"codigo":"123456"}`.

## Testes automatizados

Na IDE: botão de testes do VS Code (*Testing*), ou clique direito na pasta `src/test/java` e **Run Tests** no IntelliJ/Eclipse. No terminal: `mvnw.cmd test` (Windows) ou `./mvnw test` (Linux/Mac); com o Maven instalado, `mvn test`.

Ficam em `src/test/java` e usam H2 em memória só para os testes (perfil `test`, administrador `admin@teste.com`) e **capturam o código do 2FA em vez de enviar e-mail**.

| Classe | O que cobre |
|---|---|
| `RegrasDeNegocioTest` | RN1 a RN4, registro sem "problema órfão", bloqueio de conta, exclusão e comunidade |
| `ProblemaCodigoUnicoTest` | Código único do Problema: geração automática, duplicidade (400), formato inválido, atualização |
| `DadosDemoSeederTest` | O seed roda sem erro, cria as ocorrências em estados variados, deixa as contas de exemplo entrarem só com a senha e não duplica dados |
| `AtrasoAgendadoTest` | Estatísticas públicas não gravam nada; a tarefa agendada aplica a RN4 |
| `AutenticacaoTest` | Login, 2FA por e-mail (código de uso único), bloqueio por tentativas, ativar/desativar 2FA, logout |
| `ApiPermissoesTest` | Validação do cadastro, quem acessa o quê (morador x administrador), registro completo, categorias, comentários, fotos |
| `CodigoEmailServiceTest` | Código de 6 dígitos e hash do código |

Não há testes automatizados das telas (JavaScript).

## Front-end

As telas ficam em `src/main/resources/static/` (HTML + `app.css` + `core.js`, sem build) e são servidas pela própria aplicação. O layout parte do protótipo "Cidade Ativa" feito no Stitch.

Dois perfis: **munícipe** (menu no topo) e **equipe da prefeitura / administrador** (barra lateral).

| Tela | Arquivo | Quem |
|---|---|---|
| Início (números reais, como funciona, categorias) | `index.html` | todos |
| Entrar (senha + código do 2FA na mesma tela) | `login.html` | todos |
| Criar conta / completar cadastro do Google ou GitHub | `cadastro.html` | todos |
| Nova ocorrência (mapa, endereço, fotos, confirmação) | `registro.html` | morador |
| Minhas ocorrências (busca, filtros, estado vazio) | `minhas-solicitacoes.html` | morador |
| Detalhe da ocorrência (linha do tempo, fotos, comentários; gestão para a equipe) | `detalhe.html?id=` | dono ou equipe |
| Meu perfil (dados, 2FA, excluir conta) | `perfil.html` | logado |
| Comunidade (mapa + lista, botão Apoiar) | `comunidade.html` | logado |
| Notificações | `notificacoes.html` | logado |
| Ajuda, Termos e privacidade, Acesso negado, Página não encontrada | `ajuda.html`, `termos.html`, `acesso-negado.html`, `error/404.html` | todos |
| Visão geral (contadores, mapa, mais urgentes) | `painel.html` | equipe |
| Ocorrências (filtros, busca, iniciar atendimento) | `ocorrencias.html` | equipe |
| Pessoas (bloquear, desbloquear, excluir) | `pessoas.html` | equipe |
| Categorias (criar, editar, ativar, excluir) | `categorias.html` | equipe |
| Relatórios (gráficos e exportar CSV) | `relatorios.html` | equipe |

- O mapa usa Leaflet e OpenStreetMap (precisa de internet; sem internet a página funciona e mostra um aviso no lugar do mapa). O centro inicial é `MAPA.centro`, no `core.js`.
- As fontes (Space Grotesk, Hanken Grotesk, JetBrains Mono) vêm do Google Fonts; sem internet, valem as fontes do sistema.
- Os ícones são SVG embutidos no `core.js`.

## Autenticação e segurança

- **CPF:** os dígitos verificadores são validados no cadastro. **Troca de senha** (`PUT /pessoas/{id}` com `senha`) exige o campo `senhaAtual` correto.
- **Concorrência:** a tabela de solicitações ganhou a coluna `versao`; edições simultâneas retornam 409.
- **Senha:** hash BCrypt (mínimo 8 caracteres). Sessão por cookie (Spring Security).
- **2FA por e-mail:** a lógica está no `AuthService`; o `AuthController` só cuida de HTTP e de sessão. Depois da senha, o sistema pede um código de 6 dígitos (vale 10 min, uso único, só o hash fica guardado, 5 tentativas por código, espera entre reenvios).
- **Envio de e-mail (SMTP):** copie `mail.properties.example` para `mail.properties` na raiz, preencha e reinicie. Sem esse arquivo, o código aparece no console.
- **Login social (Google/GitHub), opcional:** copie `oauth.properties.example` para `oauth.properties`, preencha e reinicie. Sem o arquivo, os botões não aparecem.
- **Bloqueio por tentativas:** 5 falhas (senha ou código) para o mesmo e-mail e o mesmo IP bloqueiam por 5 minutos. Os contadores ficam em memória e são limpos periodicamente.
- **API protegida:** só cadastro (`POST /pessoas`), login, `/publico/**` e as páginas estáticas são públicos.
- **Administrador:** quem é da equipe vem **só** de `app.admins` (e-mails separados por vírgula; variável `APP_ADMINS`). No perfil de desenvolvimento o valor padrão é `admin@cidadeativa.com`, conta criada pelo seed antes de qualquer visitante. **Ninguém vira administrador por ser o primeiro cadastro**: esse comportamento antigo só existe se `app.admin.primeiro-cadastro=true` for ligado de propósito (apenas demonstração local; o log avisa). O cadastro por senha não confirma a posse do e-mail, então **cadastre as contas da equipe antes de abrir o sistema ao público**.
- **CSRF:** o token do Spring fica desligado (o front usa a mesma origem e cookie de sessão). A proteção vem de `OrigemConfiavelFilter`: requisições que alteram dados (POST/PUT/PATCH/DELETE) só passam se o cabeçalho `Origin` for do próprio site (ou estiver em `app.origens-confiaveis`) ou se `Sec-Fetch-Site` não for cross-site; o cookie de sessão é `HttpOnly` e `SameSite=Lax`. Recomendação futura: token CSRF completo (exige ajustar o front e os testes).

## Permissões

- **Morador:** vê e comenta só as próprias solicitações; edita só a própria conta (`PUT /pessoas/me`).
- **Administrador:** `GET /solicitacoes`, `PATCH /solicitacoes/{id}/status`, `GET /pessoas`, bloqueio de pessoas, `POST/PUT/DELETE /problemas`, `POST/PUT/DELETE /categorias`, console do H2.
- **Público:** `GET /categorias`, `GET /publico/estatisticas`, cadastro e login.
- **Logado:** comunidade, notificações, fotos e linha do tempo das próprias ocorrências.

## Endpoints

### Pessoa
| Verbo | Rota | Ação |
|---|---|---|
| POST | /pessoas | Cadastrar pessoa |
| GET | /pessoas | Listar todas (equipe) |
| GET | /pessoas/{id} | Buscar por id |
| PUT | /pessoas/{id} | Atualizar |
| PUT | /pessoas/me | Atualizar a própria conta |
| PATCH | /pessoas/{id}/bloqueio | Bloquear por N dias (`{"dias":7}`; 0 desbloqueia) |
| GET | /pessoas/{id}/solicitacoes | Listar as solicitações da pessoa (a própria pessoa ou a equipe) |
| DELETE | /pessoas/{id} | Excluir (bloqueado se houver solicitações) |

### Problema
| Verbo | Rota | Ação |
|---|---|---|
| POST | /problemas | Cadastrar problema (equipe) |
| GET | /problemas | Listar todos |
| GET | /problemas/busca?localizacao={texto} | Buscar por localização (query method) |
| GET | /problemas/categoria/{categoria} | Listar por categoria |
| GET | /problemas/prioridade/{prioridade} | Listar por prioridade |
| GET | /problemas/{id} | Buscar por id |
| PUT | /problemas/{id} | Atualizar (equipe) |
| GET | /problemas/{id}/solicitacoes | Listar as solicitações do problema (equipe) |
| DELETE | /problemas/{id} | Excluir (bloqueado se estiver em uso) |

### Solicitação
| Verbo | Rota | Ação |
|---|---|---|
| POST | /solicitacoes/completo | Registrar problema + solicitação numa transação (usado pela tela) |
| POST | /solicitacoes | Registrar solicitação (`problemaId` e `pessoaId`) |
| GET | /solicitacoes | Listar todas (equipe) |
| GET | /solicitacoes/{id} | Buscar por id (dono ou equipe) |
| PATCH | /solicitacoes/{id}/status | Atualizar status (equipe) |
| GET | /solicitacoes/pessoa/{pessoaId} | Listar as de uma pessoa |
| GET | /solicitacoes/problema/{problemaId} | Listar as de um problema (equipe) |
| GET | /solicitacoes/status/{status} | Listar por status (equipe) |
| GET, POST | /solicitacoes/{id}/atualizacoes | Linha do tempo e comentários |
| GET, POST | /solicitacoes/{id}/anexos | Fotos (JPG/PNG/WebP, até 5 MB; até 5 por ocorrência) |
| GET | /anexos/{anexoId} | Baixar uma foto |
| POST | /solicitacoes/{id}/apoio | Apoiar ou retirar o apoio (comunidade) |

### Demais
| Verbo | Rota | Ação |
|---|---|---|
| GET | /comunidade | Ocorrências da cidade, sem dados de quem registrou |
| GET | /categorias | Listar categorias (aberto) |
| POST, PUT, DELETE | /categorias, /categorias/{id} | Gerenciar categorias (equipe) |
| GET | /notificacoes | Minhas notificações |
| POST | /notificacoes/lidas, /notificacoes/{id}/lida | Marcar como lidas |
| GET | /publico/estatisticas | Números gerais (somente leitura) |
| GET | /dashboard/resumo | Indicadores para o dashboard (equipe): totais por status, tempo médio, por categoria, bairro, equipe e mês. Filtros opcionais: `de`, `ate`, `bairroId`, `categoria`, `equipeId` |
| GET | /relatorios/exportar?formato=excel\|pdf | Exporta o relatório em Excel (6 abas) ou PDF, com os mesmos filtros do dashboard (equipe) |

### Autenticação
| Verbo | Rota | Ação |
|---|---|---|
| GET | /auth/disponibilidade?campo=email\|cpf&valor= | Se o e-mail/CPF já existe (120 consultas por minuto por IP) |
| POST | /auth/login | E-mail e senha; devolve `requer2fa` |
| POST | /auth/2fa/verify | Código da etapa 2 do login |
| POST | /auth/2fa/reenviar | Reenvia o código |
| GET | /auth/me | Pessoa logada (inclui `admin`) |
| POST | /auth/logout | Encerra a sessão |
| GET | /auth/config | Provedores sociais disponíveis |
| GET | /auth/oauth/pendente | Login social aguardando cadastro |
| POST | /auth/oauth/cadastro | Conclui o cadastro de quem veio do Google/GitHub |
| POST | /auth/2fa/ativar/enviar, /auth/2fa/ativar | Ativar o 2FA (envia e confirma o código) |
| POST | /auth/2fa/desativar | Desativar o 2FA (exige a senha) |

## Tecnologias
Java 17 · Spring Boot 3.5 (Web, Data JPA, Validation, Security, OAuth2 Client, Mail, DevTools) · H2 · Maven · Leaflet (mapa).


## Configuração, perfis e variáveis de ambiente

Nenhum segredo vai para o Git: `oauth.properties` e `mail.properties` estão no `.gitignore` (use os `.example` como modelo). Qualquer propriedade pode ser definida por variável de ambiente (ex.: `APP_ADMINS`, `SPRING_DATASOURCE_URL`).

| Propriedade / variável | Obrigatória? | Para quê |
|---|---|---|
| `app.admins` / `APP_ADMINS` | **Sim em produção** (perfil `prod`); em desenvolvimento o padrão é `admin@cidadeativa.com` | E-mails da equipe (administradores). Sem isso, nenhuma conta de administrador existe. |
| `app.admin.primeiro-cadastro` | Não (padrão `false`) | Só demonstração local: o primeiro cadastro vira administrador quando `app.admins` está vazio. |
| `spring.security.oauth2.client.registration.google.client-id` / `...client-secret` (`SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GOOGLE_CLIENT_ID` / `..._CLIENT_SECRET`) | Não | Login com Google. Sem elas a aplicação **inicia normalmente** e os botões sociais não aparecem. O mesmo vale para `github`. |
| `spring.mail.host`, `spring.mail.port`, `spring.mail.username`, `spring.mail.password` (`SPRING_MAIL_*`) | Não, mas necessária para o 2FA por e-mail em produção | Envio do código. Sem SMTP o código vai para o console só em desenvolvimento (`app.email.log-codigo=true`); no perfil `prod` ele **não** é escrito no log. |
| `app.seed.ativo`, `app.seed.senha`, `app.seed.senha-admin` | Não | Dados de demonstração (senhas conhecidas!). Desligados no perfil `prod`. `senha-admin` define uma senha própria para a conta da equipe do seed. |
| `app.uploads.limpeza` | Não (padrão `true`) | Remove da pasta de uploads, uma vez por dia, arquivos sem registro no banco e com mais de 24 h. Use `false` se mantém fotos antigas com banco em memória. |
| `app.origens-confiaveis` | Não | Origens extras aceitas para escrita (ex.: o domínio público atrás de um proxy que altera o cabeçalho `Host`). |
| `SPRING_DATASOURCE_URL` (e `_USERNAME`/`_PASSWORD`) | Não | Banco de dados. Padrão: H2 (memória em dev, arquivo em `prod`). |

**Produção:** rode com `--spring.profiles.active=prod` e defina `APP_ADMINS`. O perfil `prod` (`application-prod.properties`) desliga o seed, o console do H2 e o log do código de 2FA, exige cookie de sessão por HTTPS e esconde detalhes de erro. Coloque a aplicação atrás de HTTPS.

Execução (use `mvnw.cmd` no Windows ou `./mvnw` no Linux/Mac no lugar de `mvn`, se não tiver o Maven instalado): `mvn clean test` (testes), `mvn clean package` (gera o `.jar` em `target/`) e `mvn spring-boot:run` (desenvolvimento) ou `mvn spring-boot:run -Dspring-boot.run.profiles=prod`.


## Equipes, funcionários, avaliações e preferências (Etapa 2)

Estrutura e regras no backend. As telas que consomem estes endpoints entram nas etapas seguintes (por enquanto, use Postman ou o teste automatizado `Etapa2EstruturaTest`).

| Método e rota | Quem | O que faz |
|---|---|---|
| `GET/POST /equipes`, `GET/PUT /equipes/{id}` | Administrador | Lista, cria, consulta e edita equipes (nome único; `especialidades` = códigos de categorias existentes). |
| `PATCH /equipes/{id}/situacao` `{ "ativa": false }` | Administrador | Ativa/desativa. Equipes **não são apagadas**; não desativa se houver solicitações em aberto. |
| `GET /equipes/{id}/solicitacoes` | Administrador | Solicitações encaminhadas à equipe. |
| `GET /equipes/minha/solicitacoes` | Funcionário | Solicitações da própria equipe (o vínculo é conferido no banco a cada chamada). |
| `GET/POST /funcionarios`, `PATCH/DELETE /funcionarios/{id}` | Administrador | Vincula uma **conta já cadastrada** (por e-mail) a uma equipe, muda equipe/cargo/ativo, ou remove só o vínculo. |
| `PATCH /solicitacoes/{id}/equipe` | Administrador | Encaminha a uma equipe (e, opcionalmente, a um funcionário dela), com previsão de atendimento e observação. Registra na linha do tempo e avisa o cidadão. **Não muda o status.** |
| `POST /solicitacoes/{id}/avaliacao` `{ "nota": 1-5, "comentario" }` | Quem registrou | Avalia depois de encerrada. Uma avaliação por solicitação. |
| `GET /solicitacoes/{id}/avaliacao` | Dono ou administrador | 200 com a avaliação, ou 204 se ainda não existe. |
| `GET /avaliacoes/resumo` | Administrador | Total, média e quantidade por nota (1 a 5). |
| `GET/PUT /notificacoes/preferencias` | Qualquer conta | Preferências da própria conta (status, equipe, observação pública, conclusão, ocorrência próxima com raio e ponto, e-mail). Sem registro salvo valem os padrões. |

**Papéis:** `ROLE_FUNCIONARIO` é concedido no login a quem tem vínculo ativo com uma equipe. Não dá acesso administrativo. Um vínculo novo vale a partir do próximo login; desligar um funcionário vale imediatamente nas consultas dele (o banco é conferido a cada chamada).

**Contrato alterado (somente acréscimos):** `SolicitacaoResponseDTO` ganhou `equipeId`, `equipeNome`, `previsaoAtendimento`, `iniciadoEm`, `concluidoEm` e `bairro`; `ProblemaRequestDTO/ResponseDTO` ganharam `bairro` (opcional, até 80 caracteres). Clientes antigos continuam funcionando.

**Alterações no banco (criadas pelo Hibernate com `ddl-auto=update`; nenhum dado é apagado ou alterado):**
- Tabelas novas: `equipes`, `equipe_especialidades`, `funcionarios`, `avaliacoes`, `preferencias_notificacao`.
- Colunas novas, todas **anuláveis**: `solicitacoes.equipe_id`, `previsao_atendimento`, `iniciado_em`, `concluido_em`; `problemas.bairro`.
- Restrições: `funcionarios.pessoa_id` único (uma pessoa, um vínculo), `avaliacoes.solicitacao_id` único (uma avaliação por solicitação), `equipes.nome` único, `preferencias_notificacao.pessoa_id` único.
- Faça backup do banco em arquivo antes de subir esta versão.

**Decisões de negócio (conservadoras, mude se discordar):**
1. Funcionário = conta existente vinculada a uma equipe (a pessoa se cadastra; a administração vincula). Administradores não são vinculados.
2. Encaminhar não muda o status; a máquina de estados (análise, aprovação, atendimento, conclusão, recusa) vem na Etapa 3.
3. Equipe desativada não recebe solicitações e não pode ser desativada com solicitações em aberto.
4. Uma avaliação por solicitação, mesmo que ela seja reaberta e encerrada de novo.
5. `bairro` só é gravado quando informado no cadastro (nunca deduzido), então os indicadores por bairro só cobrem ocorrências que o tiverem.


## Catálogo ampliado de categorias (Expansão, fatia 1)

As categorias agora têm **grupo** (ex.: "Vias públicas", "Drenagem") e o sistema vem com 12 grupos e 60 categorias (as 6 originais + 54 novas).

- **Como é aplicado:** `CatalogoCategoriasSeeder` roda a cada inicialização e é **idempotente**: cria só as categorias que faltam (por nome), preenche o grupo das originais e **nunca altera** nome, ícone, situação ou código do que a equipe já editou. Para não recriar uma categoria que a equipe não quer, **desative-a** (não exclua). Desligue com `app.categorias.catalogo-completo=false`.
- **Bancos já existentes:** funciona sem migração manual. O Hibernate acrescenta a coluna anulável `categorias.grupo`.
- **API:** `GET /categorias` devolve `grupo`. `POST` e `PUT /categorias` aceitam `grupo` (opcional): ausente não muda; texto vazio remove. (Contrato só acrescentado.)
- **Telas:** registro de ocorrência e filtro de ocorrências agrupam por grupo; a home mostra um cartão por grupo (leva ao registro já posicionado no grupo); o filtro da comunidade passou a ser por grupo (60 botões não cabem); o admin edita o grupo em "Categorias".
- **Equivalências:** "Buracos", "Árvore caída", "Alagamento" e "Semáforo defeituoso" já eram cobertas pelas originais (*Asfalto / Buraco*, *Queda de Árvore*, *Alagamento / Bueiro*, *Semáforo / Sinalização*) e não ganharam duplicata; "Descarte irregular" é a original *Descarte Irregular*. Alguns nomes receberam complemento para fazer sentido fora do grupo (ex.: *Desnível na calçada*, *Banco de praça quebrado*).
- **Ícones:** usam os que o site já desenha (chave, lâmpada, semáforo, lixeira, árvore, gota, alerta, escudo, prédio, pessoas).


## Bairros e secretarias (Expansão, parte 1)

Base de ligação dos módulos seguintes (obras, equipamentos, fiscalizações, avisos, programação).

**Páginas novas (equipe):** `bairros.html` e `secretarias.html` (menu lateral, grupo "Cadastros"). **Alterações nas telas existentes:** o morador escolhe o próprio bairro em `perfil.html`, e o registro de ocorrência ganhou o campo "Bairro" (sugerido automaticamente pelo endereço quando coincide com um bairro cadastrado). Os dois campos só aparecem se já houver bairros cadastrados.

| Método e rota | Quem | O que faz |
|---|---|---|
| `GET /bairros`, `GET /bairros/{id}` | Qualquer conta logada | Bairros **ativos**. A equipe vê também os inativos (`?todos=true`). |
| `POST /bairros`, `PUT /bairros/{id}`, `PATCH /bairros/{id}/situacao` `{ "ativo": false }`, `DELETE /bairros/{id}` | Administrador | Cadastro completo: nome, região administrativa, limites/referências, descrição, informações ao morador, ponto central (latitude e longitude juntas). Mostra ocorrências abertas e totais. |
| `GET /secretarias`, `GET /secretarias/{id}` | Qualquer conta logada | Secretarias **ativas** (a equipe vê todas com `?todas=true`). |
| `POST/PUT /secretarias`, `PATCH /secretarias/{id}/situacao` `{ "ativa": false }`, `DELETE /secretarias/{id}` | Administrador | Nome, sigla, descrição, responsável, e-mail e telefone institucionais e as **categorias de ocorrência que atende** (códigos de categorias existentes). |
| `PUT /pessoas/me/bairro` `{ "bairroId": 1 }` | Própria conta | Escolhe o bairro (só ativo); `bairroId` nulo remove. |

**Ligações:** `Pessoa.bairro` (opcional) e `Problema.bairroOficial`. O bairro digitado na ocorrência é comparado com os cadastrados **ignorando maiúsculas e acentos**: se coincide, liga ao cadastro e usa o nome oficial; se não, guarda só o texto (nada é inventado nem descartado). Contratos só ganharam campos: `PessoaResponseDTO` (`bairroId`, `bairroNome`), `ProblemaResponseDTO` e `SolicitacaoResponseDTO` (`bairroId`).

**Banco (aditivo, nenhum dado alterado):** tabelas `bairros`, `secretarias`, `secretaria_categorias`; colunas anuláveis `pessoas.bairro_id` e `problemas.bairro_id`. Restrições: nome único (bairros e secretarias). Faça backup do banco em arquivo antes de subir.

**Decisões:** (1) "região administrativa" é um campo de texto do bairro, e "localidade" é um bairro; criar uma entidade própria de regiões fica para quando houver necessidade real de hierarquia. (2) Bairro usado por moradores ou ocorrências não é excluído, só desativado. (3) Excluir secretaria é livre por enquanto; quando serviços, obras, fiscalizações e atividades passarem a apontar para ela, o serviço de exclusão passará a recusar secretarias em uso. (4) O formulário genérico (`formModal`) ganhou o tipo `multi` (várias opções marcáveis, agrupadas).


## Equipamentos públicos, obras e arquivos (Expansão, parte 2a)

**Páginas novas:** `equipamentos.html` (catálogo com filtros, detalhe com fotos), `obras.html` (lista com filtros) e `obra.html?id=` (andamento, fotos, documentos e painel da equipe). Entram no menu superior (moradores: "Obras" e "Equipamentos") e na lateral da equipe (grupo "Cidade"). `obras-form.js` é o formulário de obra compartilhado.

| Método e rota | Quem | O que faz |
|---|---|---|
| `GET /equipamentos` `?categoria&bairroId&conservacao&busca&page&size` | Conta logada | Catálogo **paginado** (só ativos). A equipe vê também os desativados com `todos=true`. |
| `GET /equipamentos/{id}` | Conta logada | Detalhe com as fotos e documentos **públicos** (a equipe vê todos). |
| `POST/PUT /equipamentos`, `PATCH /equipamentos/{id}/situacao` `{ "ativo": false }`, `DELETE /equipamentos/{id}` | Administrador | Cadastro: nome, categoria (praça, parque, escola, unidade de saúde, ponto de ônibus, quadra, academia ao ar livre, prédio público, área de lazer, outro), descrição, endereço, bairro, coordenadas (juntas), conservação (ótimo a crítico), horário, informações, secretaria. Excluir apaga também as fotos. |
| `GET /obras` `?status&bairroId&secretariaId&equipeId&busca&page&size` | Conta logada | Obras **paginadas**. Moradores veem só as públicas; a equipe vê todas com `todas=true`. |
| `GET /obras/{id}` | Conta logada | Detalhe com histórico de atualizações, fotos e documentos (obra não pública: 404 para morador). |
| `POST /obras`, `PUT /obras/{id}`, `POST /obras/{id}/atualizacoes` `{ "texto", "novoStatus" }`, `DELETE /obras/{id}` | Administrador | Gestão da obra. **O status só muda por atualização**, com transições validadas no backend. |
| `POST /equipamentos/{id}/arquivos`, `POST /obras/{id}/arquivos` (multipart: `arquivo`, `categoria`, `titulo`, `publico`) | Administrador | Envia foto ou documento. |
| `GET /arquivos/{id}`, `DELETE /arquivos/{id}` | Conta logada / Administrador | Baixa (conforme a visibilidade) / apaga (registro e arquivo em disco). |

**Status da obra:** `PLANEJADA → EM_ANDAMENTO | CANCELADA`; `EM_ANDAMENTO → CONCLUIDA | SUSPENSA | CANCELADA`; `SUSPENSA → EM_ANDAMENTO | CANCELADA`. Concluída e cancelada são finais (não mudam nem são editadas). A data de início é preenchida ao entrar em andamento e a de conclusão ao concluir. Mudar a previsão de conclusão fica registrado no histórico. Uma obra com previsão vencida e não finalizada aparece como "Prazo vencido". Só obras planejadas ou canceladas podem ser excluídas.

**Upload seguro:** o tipo é conferido pelo **conteúdo** do arquivo (JPEG, PNG, WEBP e, para documentos, PDF), nunca pela extensão; o arquivo é salvo com nome gerado (UUID) na subpasta `uploads/arquivos`; fotos até 5 MB, PDFs até 10 MB; até 40 arquivos por item; cada arquivo é "público" (moradores veem, se o item também for visível) ou "interno" (só a equipe). O limite global de upload passou de 5 MB para 10 MB (as fotos de ocorrência continuam em 5 MB). A limpeza diária de arquivos órfãos também cobre essa pasta, sem tocar nas fotos de ocorrência (e vice-versa).

**Integração:** bairros, secretarias e equipes ligam-se a equipamentos e obras. Bairro ou secretaria em uso por equipamento ou obra não é excluído (só desativado).

**Banco (aditivo):** tabelas `equipamentos`, `obras`, `obra_atualizacoes`, `arquivos`. Cada vínculo de arquivo é uma chave estrangeira própria (`equipamento_id`, `obra_id`), para o banco garantir a integridade; as próximas partes acrescentam outras. Faça backup do banco em arquivo antes de subir.

**Correções nesta parte:** o filtro de origem (CSRF) respondia `error`/`message`, mas a API usa `erro`/`mensagem`; e o menu superior passou a recolher em 960 px (com os novos links ele estourava entre 821 e 950 px).


## Infraestrutura urbana, intervenções e materiais (Expansão, parte 2b)

**Páginas novas (só equipe):** `infraestrutura.html` (lista com filtros; a ficha abre em `infraestrutura.html?id=`) e `materiais.html`. Entram na lateral, no grupo "Cidade". **Todo o módulo é restrito à administração**: não há GET aberto a moradores (decisão desta parte, ver abaixo).

| Método e rota | Quem | O que faz |
|---|---|---|
| `GET /infraestruturas` `?tipo&bairroId&conservacao&busca&todas&page&size` | Administrador | Lista **paginada**; `todas=true` inclui as desativadas. `busca` procura em código, endereço e descrição. |
| `GET /infraestruturas/{id}` | Administrador | Ficha: dados, **intervenções**, **ocorrências ligadas** (sem dados pessoais) e arquivos. |
| `POST/PUT /infraestruturas`, `PATCH /infraestruturas/{id}/situacao` `{ "ativo": false }`, `DELETE /infraestruturas/{id}` | Administrador | Cadastro. Tipos: poste de iluminação, bueiro, trecho de via, calçada, praça, ponto de ônibus, área pública, equipamento municipal. |
| `POST /infraestruturas/{id}/intervencoes`, `PUT/DELETE /intervencoes/{id}` | Administrador | Histórico de manutenção (manutenção, reparo, inspeção, substituição) com data, descrição, equipe, obra e ocorrência opcionais. |
| `PATCH /solicitacoes/{id}/infraestrutura` `{ "infraestruturaId": 7 }` | Administrador | Liga a ocorrência a uma infraestrutura; `null` desfaz o vínculo. |
| `POST /infraestruturas/{id}/arquivos` (multipart, igual aos de obra/equipamento) | Administrador | Foto ou documento da infraestrutura. |
| `GET /materiais` `?obraId&bairroId&equipeId&de&ate&busca&page&size` | Administrador | Lançamentos **paginados** + `lancamentos` e `custoTotal` do **filtro inteiro** (não só da página). Datas `AAAA-MM-DD`. |
| `GET /materiais/{id}`, `POST /materiais`, `PUT /materiais/{id}`, `DELETE /materiais/{id}` | Administrador | Lançamento de material: material, quantidade (3 casas), unidade, custo unitário (2 casas), data, obra e/ou intervenção, equipe, observações. |

**Regras**
- **Código:** gerado como `PREFIXO-0001` (maior número já usado do tipo + 1) ou informado (letras, números e hífen, 3 a 30, gravado em maiúsculas, único). **Código e tipo não mudam depois de criados.** Dois cadastros simultâneos do mesmo tipo podem gerar o mesmo número: o banco recusa o segundo (a tela mostra erro; basta repetir).
- **Exclusão:** infraestrutura com intervenções ou ocorrências só pode ser **desativada**. Obra com intervenções ou materiais não é excluída. Intervenção com materiais lançados não é excluída nem troca de obra. Bairro com infraestrutura não é excluído (`BairroService` atualizado).
- **Infraestrutura desativada** não recebe intervenção nem ocorrência nova.
- **Intervenção:** data não pode ser futura; se a ocorrência informada já estiver ligada a **outra** infraestrutura, é recusada; a equipe escolhida precisa estar ativa.
- **Material:** exige obra e/ou intervenção; se vier só a intervenção e ela tiver obra, **a obra é herdada** (assim filtros e totais por obra enxergam o lançamento); se vierem as duas, precisam ser coerentes. Quantidade > 0, custo unitário >= 0 (zero vale, para material doado), data não futura.
- **Custo total é calculado, nunca gravado:** `quantidade x custo unitário`, arredondado a 2 casas (meio para cima). O total do filtro soma os totais **já arredondados por linha**, para bater com o que a tela mostra (0,5 x 0,01 em 3 linhas = 0,03).
- **Bairro nos filtros e na tela de materiais:** vale o da obra; se não houver, o da infraestrutura da intervenção.
- Arquivos de infraestrutura **nunca são servidos a moradores** (mesmo marcados como públicos); a tela de envio já os grava como internos.

**Banco (aditivo):** tabelas `infraestruturas`, `intervencoes`, `usos_material`; colunas anuláveis `solicitacoes.infraestrutura_id` e `arquivos.infraestrutura_id`. Nada foi removido nem tornado obrigatório.

**Decisões desta parte (revisáveis):** módulo só da administração (funcionários de equipe não acessam); ocorrência ligada à infraestrutura **só pelo administrador**, na ficha ("Ligar ocorrência", pelo número); o vínculo não gera linha na linha do tempo da ocorrência (o histórico geral de alterações é da parte 5). `SecretariaService` e `EquipeService` **não precisaram mudar**: nenhuma entidade nova aponta para secretaria, e desativar equipe não quebra o histórico de intervenções e materiais.

**Testes:** `InfraestruturaMateriaisTest` (23 testes) e `TesteBase` com a nova ordem de limpeza (materiais, intervenções, arquivos... solicitações, infraestruturas, bairros). **Não executados** (ver `RELATORIO_AUDITORIA.md`).


## Avisos, interdições e serviços públicos (Expansão, parte 3a)

**Páginas novas (moradores e equipe):** `avisos.html` e `servicos.html`. Entram no menu superior (moradores) e na lateral (equipe, grupo "Cidade"). O menu superior ficou com 8 links; para caber foi compactado em larguras médias (ver `app.css`, regras a partir de 961 px).

### Avisos e interdições
| Método e rota | Quem | O que faz |
|---|---|---|
| `GET /avisos` `?categoria&bairroId&busca&todos&page&size` | Conta logada | Lista **paginada**. Morador vê **só avisos publicados e vigentes hoje**; `todos=true` só vale para o administrador (rascunhos, agendados e encerrados). |
| `GET /avisos/{id}` | Conta logada | Morador recebe 404 se o aviso não estiver vigente. |
| `POST /avisos`, `PUT /avisos/{id}`, `DELETE /avisos/{id}` | Administrador | Gestão. |
| `PATCH /avisos/{id}/publicacao` `{ "ativo": true }` | Administrador | Publica; `false` volta para rascunho. |

**Regras:** categorias (obras, interdição de rua, trânsito, interrupção de serviço, limpeza programada, manutenção, emergência, geral); **vários bairros** (nenhum = cidade toda; o filtro por bairro traz os do bairro **e** os da cidade toda); vigência `inicio` (padrão: hoje) e `fim` opcional (o dia do fim ainda vale); `fim` não pode ser anterior ao `inicio`; secretaria responsável, obra e serviço relacionados são opcionais. **Situação derivada, não gravada:** rascunho, agendado, vigente ou encerrado. Morador não vê o nome de quem cadastrou, e a obra do aviso só aparece para ele se a obra for pública. Bairro, secretaria, obra e serviço citados em avisos **não são excluídos** (os serviços e checagens de exclusão foram atualizados).

### Serviços públicos (catálogo)
| Método e rota | Quem | O que faz |
|---|---|---|
| `GET /servicos-publicos` `?todos=true` | Conta logada | Lista os **ativos** (administrador pode pedir todos). Morador recebe 404 num serviço desativado. |
| `GET /servicos-publicos/{id}` | Conta logada | Detalhe. |
| `POST/PUT /servicos-publicos`, `PATCH /servicos-publicos/{id}/situacao`, `DELETE /servicos-publicos/{id}` | Administrador | Gestão. Serviço citado em aviso só pode ser desativado. |

Cada serviço tem descrição, requisitos, informações necessárias, orientações, secretaria e a categoria de ocorrência (e/ou o grupo) para o pedido. **O botão "Solicitar este serviço" não cria fluxo novo:** leva a `registro.html?categoria=CODIGO` (ou `?grupo=NOME`) e a ocorrência segue o `POST /solicitacoes/completo` de sempre.

**Catálogo inicial (`ServicoPublicoSeeder`, idempotente):** cria **9** serviços (coleta de entulho, poda de árvores, limpeza de terrenos, manutenção de vias e calçadas, iluminação pública, bueiros e drenagem, praças e áreas verdes, fiscalização de terrenos, equipamentos públicos) e nunca altera o que a equipe editou; para não recriar um, desative-o. **Os textos são orientações genéricas, sem prazos nem telefones, e precisam de revisão pela prefeitura.** Desligue com `app.servicos.catalogo=false` (já desligado no perfil de teste). O pedido original citava 10 serviços mas listava 9: o décimo não foi inventado.

**Banco (aditivo):** tabelas `avisos`, `aviso_bairros` (junção) e `servicos_publicos`. Nada foi removido nem tornado obrigatório.

**Decisões desta parte (revisáveis):** leitura aberta a qualquer conta logada (não a visitantes), com o filtro de visibilidade no serviço; sem "cancelado": despublicar devolve para rascunho; avisos não geram notificação (as notificações inteligentes são de uma parte futura); a ocorrência não é ligada automaticamente a serviço nenhum.

**Testes:** `AvisosServicosTest` (13 testes), `TesteBase` com a nova ordem de limpeza e `app.servicos.catalogo=false` no perfil de teste. **Não executados.**


## Programação de serviços e "Meu bairro" (Expansão, parte 3b)

**Páginas novas (moradores e equipe):** `programacao.html` (lista e calendário) e `meu-bairro.html`. "Meu bairro" entrou no menu superior; "Programação" entrou na lateral da equipe e é alcançada pelos moradores a partir de "Meu bairro". Com 9 links, o menu superior foi compactado em todas as larguras acima de 960 px, e a marca escrita "Cidade Ativa" some entre 961 e 1160 px (fica só o símbolo, com nome acessível).

### Programação de serviços
| Método e rota | Quem | O que faz |
|---|---|---|
| `GET /programacao` `?de&ate&bairroId&situacao&tipo&equipeId&busca&todas&page&size` | Conta logada | Lista **paginada** por data prevista. Datas `AAAA-MM-DD`. Morador vê **só atividades públicas e não canceladas**, sem responsável, equipe, observações nem autor; `todas=true` só vale para a equipe. |
| `GET /programacao/calendario?ano&mes[&bairroId][&todas]` | Conta logada | Atividades do mês (até 500) para a visão em calendário; mesmas regras de visibilidade. |
| `GET /programacao/{id}` | Conta logada | Morador recebe 404 se a atividade for interna ou cancelada. |
| `POST/PUT /programacao`, `PATCH /programacao/{id}/situacao` `{ "situacao": "EM_ANDAMENTO" }`, `DELETE /programacao/{id}` | Administrador | Gestão. |

**Regras:** tipos (poda, limpeza, manutenção de vias, manutenção de praças, inspeção, outro); responsável (texto), equipe, secretaria, bairro, local, data prevista, prazo, prioridade (padrão: média), observações internas e visibilidade (padrão: pública). O prazo não pode ser anterior à data prevista; bairro, equipe e secretaria desativados só são recusados se forem **novos** na atividade. **Situações gravadas:** programada, em andamento, concluída, cancelada. Transições: programada → em andamento, concluída ou cancelada; em andamento → programada, concluída ou cancelada; **concluída e cancelada são finais** (não reabrem nem se editam). Só se exclui atividade programada ou cancelada; em andamento e concluída ficam no histórico. **"Atrasada" não é situação, é um indicador calculado** (limite = prazo, ou a data prevista se não houver prazo, já passou e a atividade não terminou): nada "devolve" a atividade a nenhum estado, o que evita o dilema da RN4 nas solicitações. Bairro e secretaria com atividades não são excluídos (`BairroService` e `SecretariaService` atualizados).

### Meu bairro
`GET /meu-bairro[?bairroId=N]` (qualquer conta logada). Sem `bairroId` usa o bairro do perfil; se não houver nenhum, responde 400 pedindo para escolher. Qualquer pessoa pode consultar qualquer bairro. Só leitura. Devolve: dados do bairro; ocorrências **em aberto** (contagem e as 5 mais recentes); **resolvidas nos últimos 30 dias** (contagem e as 5 mais recentes); serviços programados dos **próximos 30 dias** (públicos, não finalizados); **obras em andamento** públicas; **avisos vigentes** do bairro e da cidade toda; **equipamentos** ativos (total e 8); e **problemas que se repetem** (categorias com 2 ou mais ocorrências abertas nos últimos 90 dias). **Nada identifica quem abriu uma ocorrência** (sem pessoa, descrição ou apoios; só categoria, local, prioridade, situação e datas). Reaproveita as consultas e as regras de visibilidade de cada módulo; não cria dados.

**Definições adotadas (revisáveis):** "ocorrência em aberto" é qualquer uma que não esteja encerrada (inclui em andamento e atrasada); "resolvida" é encerrada com data de conclusão nos últimos 30 dias; "recorrente" é a mesma **categoria** repetida no bairro (não a mesma localização exata); o bairro da ocorrência é o **bairro oficial** do problema.

**Banco (aditivo):** tabela `atividades_programadas`. Nada foi removido nem tornado obrigatório.

**Testes:** `ProgramacaoMeuBairroTest` (13 testes) e `TesteBase` com a nova ordem de limpeza. **Não executados.**


## Fiscalizações e Documentos (Expansão, parte 4)

**Páginas novas (só equipe):** `fiscalizacoes.html` (lista com filtros; a ficha abre em `fiscalizacoes.html?id=`) e `documentos.html`. Entram na lateral, grupo "Cidade". **Os dois módulos são restritos à administração** (nenhum GET aberto a moradores).

### Fiscalizações (vistorias)
| Método e rota | O que faz |
|---|---|
| `GET /fiscalizacoes` `?de&ate&bairroId&tipo&resultado&fiscal&busca&page&size` | Lista **paginada**, mais recentes primeiro. Datas `AAAA-MM-DD`. |
| `GET /fiscalizacoes/{id}` | Ficha: dados, **histórico** e arquivos. |
| `POST /fiscalizacoes`, `PUT /fiscalizacoes/{id}`, `DELETE /fiscalizacoes/{id}` | Cadastro. |
| `PATCH /fiscalizacoes/{id}/resultado` `{ "resultado": "IRREGULAR", "providencias": "...", "prazoRegularizacao": "2026-12-01", "observacao": "..." }` | Muda o resultado. |
| `POST /fiscalizacoes/{id}/providencias` `{ "texto": "..." }` | Acrescenta uma providência ao histórico. |
| `POST /fiscalizacoes/{id}/ocorrencia` `{ "categoria": "BURACO", "prioridade": "ALTA" }` | **Gera uma ocorrência** a partir da vistoria. |
| `PATCH /fiscalizacoes/{id}/ocorrencia` `{ "solicitacaoId": 7 }` | Liga uma ocorrência que já existe; `null` desfaz. |
| `POST /fiscalizacoes/{id}/arquivos` (multipart) | Foto ou documento da vistoria (mesmo upload seguro de obra e equipamento). |

**Regras:** data e hora da vistoria (não podem estar no futuro), local, bairro, tipo de irregularidade (obra irregular, terreno sem limpeza, ocupação indevida de área pública, calçada irregular ou obstruída, descarte irregular de resíduos, poluição sonora, outra), descrição, fiscal responsável (em branco = nome de quem cadastra), providências e prazo de regularização (não anterior à data da vistoria). **Resultado:** pendente → regular (final) ou irregular; irregular → regularizada (final). **Para marcar como irregular é preciso ter providências e prazo** (da ficha ou enviados no mesmo pedido). Regular e regularizada **travam a edição**. Todo acontecimento (registro, atualização, providência, mudança de resultado, ocorrência gerada, ligada ou desligada) vira **linha do histórico**. `prazoVencido` é um **indicador calculado** (irregular com prazo passado), não um estado. Só vistoria **pendente e sem ocorrência** pode ser excluída (fotos, documentos e histórico saem junto); as demais ficam como registro. Bairro com vistorias não é excluído.

**Gerar ocorrência:** usa o **mesmo fluxo de registro** das ocorrências (`SolicitacaoService.registrarCompleto`: categoria, RN2, prazo, histórico e notificações normais), **em nome de quem está logado**, com o local e a descrição da vistoria (bairro oficial = bairro da vistoria). **Por isso o administrador precisa ter cadastro de pessoa** (o administrador do perfil de desenvolvimento tem; sem cadastro a API responde 400 com essa explicação). Vistoria regular não gera ocorrência, e cada vistoria tem no máximo uma.

### Documentos e laudos
| Método e rota | O que faz |
|---|---|
| `GET /documentos` `?categoria&tipoEntidade&entidadeId&autor&de&ate&busca&incluirFotos&page&size` | Lista **paginada** de todos os arquivos de equipamentos, obras, infraestruturas e fiscalizações, com a entidade a que cada um pertence. Por padrão **só documentos** (fotos entram com `incluirFotos=true`). `entidadeId` exige `tipoEntidade` (EQUIPAMENTO, OBRA, INFRAESTRUTURA ou FISCALIZACAO), porque os ids de tipos diferentes se repetem. |
| `POST /documentos` (multipart: `tipoEntidade`, `entidadeId`, `arquivo`, `categoria`, `titulo`, `publico`) | Anexa um documento a qualquer uma dessas entidades pelo upload seguro existente. |
| `GET /arquivos/{id}` e `DELETE /arquivos/{id}` | Download e remoção (já existiam). |

Arquivos de infraestrutura e fiscalização **nunca são servidos a moradores**, mesmo marcados como públicos. A tela de documentos lista as 50 entidades mais recentes de cada tipo para anexar; para outra, anexe pela página da entidade.

**Banco (aditivo):** tabelas `fiscalizacoes` e `fiscalizacao_historico`; coluna anulável `arquivos.fiscalizacao_id`. Nada foi removido nem tornado obrigatório.

**Decisões desta parte (revisáveis):** módulos só da administração; a lista de tipos de irregularidade e os nomes dos resultados foram escolhidos por mim (o pedido não os definia); "providência" é registrada como linha do histórico (não há tabela própria de providências); fotos e documentos da vistoria são sempre internos na tela.

**Testes:** `FiscalizacoesDocumentosTest` (15 testes) e `TesteBase` com a nova ordem de limpeza. **Não executados.**


## Ocorrência ampliada e integração (Expansão, parte 5)

**Páginas:** a tela de detalhe da ocorrência (`detalhe.html`) ganhou o painel **"Informações complementares"** (script `ocorrencia-extra.js`), a marca de foto **antes/depois** e um botão "Registros relacionados" para a equipe; `relacionados.html` (só equipe) lista o que está ligado a um bairro, obra, secretaria ou ocorrência, e há links "Relacionados" em `bairros.html`, `secretarias.html` e `obra.html`.

### Informações complementares da ocorrência
| Método e rota | Quem | O que faz |
|---|---|---|
| `GET /solicitacoes/{id}/detalhes` | Dono da ocorrência ou equipe | Os campos que **se aplicam à categoria** (com opções), os valores atuais e se ainda dá para editar (`editavel`). |
| `PUT /solicitacoes/{id}/detalhes` | Dono ou equipe | Grava os campos (todos opcionais; o que vier vazio limpa o valor). |
| `GET /solicitacoes/{id}/alteracoes` | **Só equipe** | Histórico de alterações (até 200, mais recentes primeiro). |

**Campos** (nenhum obrigatório): endereço completo, desde quando acontece, frequência (uma vez, de vez em quando, com frequência, o tempo todo), nível de risco (baixo a crítico), impacto na circulação (nenhum, parcial, total), impacto nos moradores (nenhum a grave), pessoas afetadas, imóveis atingidos, precisa interditar. **Só da equipe** (o morador lê, não escreve): secretaria responsável e justificativa de recusa ou cancelamento. A justificativa de **encerramento** já existia (campo `resolucao`) e aparece no mesmo painel, só leitura.

**Variação por categoria** (pelo grupo da categoria, `CampoOcorrencia`): vias públicas, calçadas e sinalização → circulação, risco, pessoas afetadas e interdição (sem impacto nos moradores nem imóveis); iluminação → risco e impacto nos moradores; drenagem e arborização → risco para pessoas e imóveis, circulação e interdição; limpeza urbana e espaços públicos → risco, circulação e moradores; **grupo vazio ou desconhecido → todos os campos do morador**. Mandar valor para um campo que não se aplica à categoria dá 400. Esta tabela é uma decisão minha, fácil de ajustar.

**Regras:** data de início não pode ser futura; pessoas afetadas de 0 a 1.000.000; imóveis de 0 a 100.000; endereço até 300 caracteres; secretaria ativa. Quem não é da equipe e tenta enviar secretaria ou justificativa recebe 403. O dono **não edita mais depois que a ocorrência é encerrada** (a equipe edita sempre). O acesso (dono ou equipe, sem vazar a existência de ocorrência alheia) usa a mesma checagem da tela de detalhe. As informações são preenchidas **depois** de abrir a ocorrência, no detalhe; o formulário de registro não mudou.

**Histórico de alterações** (`HistoricoAlteracaoService`, tabela genérica `historico_alteracoes`): cada campo complementar que muda gera uma linha (campo, valor anterior, valor novo, autor e data; limpar mostra "vazio"; reenviar o mesmo valor não gera linha). Também registra a **ligação da ocorrência com uma infraestrutura**. As mudanças de status e os comentários continuam na linha do tempo da ocorrência; obras e fiscalizações têm o histórico delas. Só a equipe consulta.

### Fotos antes e depois
O mecanismo de fotos da ocorrência (`/solicitacoes/{id}/anexos`) ganhou a marca opcional **antes/depois**, **só da equipe**: `POST /solicitacoes/{id}/anexos` aceita `momento` (ANTES ou DEPOIS) quando quem envia é da equipe (morador recebe 403), e `PATCH /anexos/{id}/momento` `{ "momento": "ANTES" }` marca ou limpa (`null`) uma foto que já existe. A lista de fotos devolve `momento` e `momentoRotulo`. Nenhuma tabela de arquivos nova.

### Registros relacionados (só equipe)
`GET /bairros/{id}/relacionados`, `/obras/{id}/relacionados`, `/secretarias/{id}/relacionados`, `/solicitacoes/{id}/relacionados`. Cada grupo traz o total e os 8 mais recentes: **bairro** → ocorrências, obras, equipamentos, fiscalizações, infraestruturas, programação, avisos (do bairro e da cidade toda); **obra** → materiais (com o custo total), documentos e fotos, intervenções em infraestruturas, avisos; **secretaria** → programação, obras, equipamentos, avisos, serviços; **ocorrência** → infraestrutura, fiscalizações, intervenções, materiais usados nas intervenções (com o custo total), outras ocorrências do mesmo problema. A infraestrutura já listava ocorrências e manutenções na própria ficha. Só lê; não cria dado.

**Banco (aditivo):** tabelas `ocorrencia_detalhes` (1:1 com a solicitação) e `historico_alteracoes`; coluna anulável `anexos.momento`. Nada foi removido nem tornado obrigatório. `SecretariaService` não exclui secretaria que é responsável por alguma ocorrência.

**Decisões desta parte (revisáveis):** detalhes em tabela própria em vez de novas colunas em `solicitacoes`; sem estado "recusada" (a justificativa de recusa é um texto da equipe, e a máquina de estados continua pendente); "vistorias" e "materiais usados" da ocorrência aparecem em "Relacionados" (derivados das ligações que já existem), não como campos próprios; antes/depois é uma marca no `Anexo` existente, não um segundo mecanismo de fotos.

**Testes:** `OcorrenciaAmpliadaTest` (14 testes) e `TesteBase` com a nova ordem de limpeza. **Não executados.**


## Telas de equipes e avaliação, avaliação do atendimento e página inicial (parte 6a)

**Páginas:** `equipes.html` (só equipe, lateral > Cadastros), painel **"Avaliação do atendimento"** no detalhe da ocorrência encerrada (script `ocorrencia-extra.js`) e nova seção **"Como a cidade está agora"** em `index.html`. Nenhum endpoint de equipe, funcionário ou avaliação foi alterado: as telas usam os que já existiam.

### Equipes, funcionários e avaliação (`equipes.html`)
- **Avaliação do atendimento:** média, total e quantas avaliações por nota (`GET /avaliacoes/resumo`).
- **Equipes:** lista com especialidades, funcionários ativos e solicitações em aberto; criar e editar (`POST/PUT /equipes`; especialidades uma por linha) e ativar/desativar (`PATCH /equipes/{id}/situacao`; o backend recusa desativar equipe com solicitações em aberto).
- **Funcionários da equipe:** listar, adicionar pelo e-mail de uma conta já cadastrada (`POST /funcionarios`), mudar de equipe ou de cargo, ativar/desativar e remover (`PATCH`/`DELETE /funcionarios/{id}`).

### Avaliação do atendimento (ocorrência encerrada)
No detalhe da ocorrência **encerrada**, o dono vê o botão "Avaliar o atendimento" (nota de 1 a 5 e comentário opcional de até 500 caracteres; `POST /solicitacoes/{id}/avaliacao`, uma única vez, regra que já existia no backend). Depois de avaliada, o painel mostra a nota e o comentário; a equipe vê a avaliação (ou "ainda não avaliou"). O painel só aparece para ocorrências encerradas.

### Página inicial: destaques públicos
`GET /publico/destaques` (aberto a qualquer visitante, como `/publico/estatisticas`):
- **Indicadores:** ocorrências em aberto, resolvidas nos últimos 30 dias, tempo médio de resolução (dias, 1 casa; calculado sobre as encerradas no último ano; vazio se não houver nenhuma), obras em andamento (só as públicas) e avisos vigentes.
- **Recentes:** as 5 ocorrências em aberto mais recentes. **Mais apoiadas:** as 5 em aberto com mais apoios (só as que têm pelo menos 1).
- **Anonimato:** cada item traz só código, categoria, bairro (se houver), situação, data e número de apoios. **Nunca** endereço, descrição, coordenadas, nome ou e-mail (há teste conferindo que nada disso aparece na resposta). As estatísticas e indicadores antigos da home continuam como estavam.

**Banco:** nenhuma alteração.

**Decisões desta parte (revisáveis):** o visitante sem login vê só dados agregados e anônimos (sem o endereço, que na tela de comunidade, após login, aparece); o link da home leva à comunidade (que pede login); a avaliação por equipe (média por equipe) **não foi feita**, porque o backend só tem o resumo geral; o painel de avaliação não aparece nas ocorrências ainda abertas.

**Testes:** `PublicoDestaquesTest` (6 testes). **Não executados.**


## Detecção de duplicados e notificações inteligentes (parte 6b)

### Ocorrências parecidas (`POST /solicitacoes/duplicados`, qualquer conta logada)
Corpo: `{ "categoria": "BURACO", "latitude": ..., "longitude": ..., "localizacao": "...", "descricao": "..." }` (só a categoria é obrigatória). Devolve até 5 ocorrências **abertas** (não encerradas) da **mesma categoria**: com coordenadas, as que estão a **até 150 m** (as que não têm coordenadas não entram); sem coordenadas, as de **mesmo endereço** (sem acento nem caixa; um contido no outro, com pelo menos 5 letras); sem coordenadas nem endereço útil, lista vazia. Ordem: mais perto primeiro. Cada item traz código, categoria, endereço, situação, data, **apoios**, distância (nula quando a comparação foi por endereço), **similaridade da descrição** (0 a 100, semelhança de palavras; só destaca, não filtra), `jaApoiou` e `propria`. Compara só as 300 abertas mais recentes da categoria.

**Nunca bloqueia o cadastro.** No formulário de registro, ao clicar em "Registrar ocorrência", se houver parecidas aparece o painel "Já existe algo parecido por aqui": "Apoiar esta" (usa o `POST /solicitacoes/{id}/apoio` que já existia; o apoio não envia o registro), "Ver na comunidade" e **"Registrar mesmo assim"**. A verificação vale de novo se a pessoa muda a categoria ou o endereço; se ela falhar, o registro segue normalmente.

### Notificações inteligentes
- **Respeitam as preferências** de cada pessoa (que até aqui existiam mas não eram usadas): **mudança de status** (inclui aviso de atraso), **equipe designada**, **comentário da prefeitura**, **ocorrência concluída** (opção própria: encerrar deixa de depender de "status atualizado"), **ocorrência perto de mim** e **cópia por e-mail**. Sem preferência salva valem os padrões (os quatro primeiros ligados; "perto de mim" e e-mail desligados). Os avisos de serviço para a equipe ("Nova solicitação…", comentário do morador) **não dependem de preferência**.
- **Sem duplicar:** um aviso **idêntico** (mesmo texto e mesma ocorrência) que a pessoa **ainda não leu**, recebido nas últimas 24 horas, não é repetido. Depois de lido, pode voltar. O histórico da ocorrência continua registrando tudo; só o aviso do sino é que não se repete.
- **Ocorrência perto de mim:** ao registrar uma ocorrência com coordenadas, quem ligou a opção e definiu o **ponto de referência** a até o **raio escolhido** (0,1 a 20 km, distância em linha reta) recebe um aviso com o código, a categoria, o endereço e a distância aproximada. Quem abriu a ocorrência não é avisado dela. Sem coordenadas na ocorrência, ninguém é avisado por proximidade. (O backend já exigia o ponto de referência para ligar essa opção.)
- **Cópia por e-mail** (melhor esforço): se a pessoa ligou "por e-mail" **e** o servidor de e-mail estiver configurado (`mail.properties`), cada aviso criado também vai por e-mail; sem servidor configurado ou se o envio falhar, nada quebra e o aviso do sino continua existindo.
- **Tela de preferências:** cartão "Notificações" no **perfil** (`perfil.html`): um interruptor por motivo, "Usar minha localização atual" para definir o ponto de referência, "Remover o ponto", raio em km e "Receber também por e-mail".

**Banco:** nenhuma alteração.

**Decisões desta parte (revisáveis):** raio de 150 m e limite de 5 resultados fixos no código; a descrição só entra como destaque; duplicados só entre ocorrências **abertas**; o dedupe só vale para o que ainda não foi lido; a equipe não tem opção de desligar os avisos de serviço; cópia por e-mail só texto simples; não há agrupamento de avisos em "resumo diário".

**Testes:** `DuplicadosTest` (8), `NotificacoesInteligentesTest` (14) e `NotificacaoEmailTest` (4, com o servidor de e-mail simulado por `@MockitoBean`). **Não executados.**
