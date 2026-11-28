# Manual do usuário: Cidade Ativa

Este manual explica, passo a passo, como usar o Cidade Ativa: tanto a **parte pública** (para o morador, que chamamos de *munícipe*) quanto a **parte administrativa** (para a equipe da prefeitura). Cada tela tem a explicação de para que serve, de como usar e das regras que o sistema aplica.

## Sumário

1. [O que é o Cidade Ativa](#1-o-que-é-o-cidade-ativa)
2. [Antes de começar](#2-antes-de-começar)
3. [Parte pública (munícipe)](#3-parte-pública-munícipe)
   - [3.1 Página inicial](#31-página-inicial)
   - [3.2 Criar uma conta](#32-criar-uma-conta)
   - [3.3 Entrar e sair](#33-entrar-e-sair)
   - [3.4 Registrar uma ocorrência](#34-registrar-uma-ocorrência)
   - [3.5 Categorias disponíveis](#35-categorias-disponíveis)
   - [3.6 Minhas ocorrências](#36-minhas-ocorrências)
   - [3.7 Detalhe de uma ocorrência](#37-detalhe-de-uma-ocorrência)
   - [3.8 Status e prazos](#38-status-e-prazos)
   - [3.9 Comunidade](#39-comunidade)
   - [3.10 Meu bairro](#310-meu-bairro)
   - [3.11 Obras, Avisos, Serviços e Equipamentos](#311-obras-avisos-serviços-e-equipamentos)
   - [3.12 Notificações](#312-notificações)
   - [3.13 Meu perfil](#313-meu-perfil)
   - [3.14 Ajuda e Termos](#314-ajuda-e-termos)
4. [Parte administrativa (equipe)](#4-parte-administrativa-equipe)
   - [4.1 Quem é da equipe e o menu lateral](#41-quem-é-da-equipe-e-o-menu-lateral)
   - [4.2 Visão geral](#42-visão-geral)
   - [4.3 Ocorrências](#43-ocorrências)
   - [4.4 Pessoas](#44-pessoas)
   - [4.5 Cadastros: Categorias, Bairros, Secretarias e Equipes](#45-cadastros-categorias-bairros-secretarias-e-equipes)
   - [4.6 Cidade: Obras, Equipamentos, Programação, Avisos e Serviços](#46-cidade-obras-equipamentos-programação-avisos-e-serviços)
   - [4.7 Infraestrutura, Fiscalizações, Documentos e Materiais](#47-infraestrutura-fiscalizações-documentos-e-materiais)
   - [4.8 Relatórios e Dashboard](#48-relatórios-e-dashboard)
   - [4.9 Registros relacionados](#49-registros-relacionados)
5. [Regras que o sistema aplica sozinho](#5-regras-que-o-sistema-aplica-sozinho)
6. [Problemas comuns e soluções](#6-problemas-comuns-e-soluções)
7. [Roteiro para apresentar o sistema](#7-roteiro-para-apresentar-o-sistema)
8. [Glossário](#8-glossário)

---

## 1. O que é o Cidade Ativa

O Cidade Ativa é um sistema para **cuidar da zeladoria da cidade**: o morador avisa a prefeitura sobre um problema (um buraco, uma lâmpada apagada, um alagamento) e acompanha a solução. A equipe da prefeitura recebe cada aviso, atende, registra o que foi feito e mostra à população o que está acontecendo (obras, avisos, serviços, calendário de manutenção).

### Os dois perfis

| Perfil | Quem é | O que faz |
|---|---|---|
| **Munícipe** | Qualquer pessoa que cria uma conta pelo site | Registra ocorrências, acompanha o andamento, apoia ocorrências de outras pessoas, consulta obras, avisos, serviços e equipamentos da cidade |
| **Equipe da prefeitura** (administrador) | Contas definidas pela própria prefeitura | Atende as ocorrências, cadastra bairros, categorias, equipes e obras, publica avisos e acompanha números e relatórios |

### Palavras que aparecem o tempo todo

- **Ocorrência:** um problema registrado no sistema. Também aparece como "solicitação".
- **Protocolo:** o número da ocorrência, no formato `#URB-0001`. É com ele que você a acompanha.
- **Status:** em que ponto está a ocorrência (Aberta, Em andamento, Atrasada ou Encerrada).
- **Prazo:** a data limite para a prefeitura atender. Depende da prioridade.
- **Categoria:** o tipo de problema (por exemplo, "Asfalto / Buraco" ou "Poste apagado").

---

## 2. Antes de começar

### 2.1 Como abrir o sistema

Com a aplicação rodando (veja *Como rodar* no `README.md`), abra no navegador:

**http://localhost:8080/**

### 2.2 Contas de exemplo

Ao subir pela primeira vez, o sistema cria dados de demonstração para você poder testar já. **A senha de todas as contas de exemplo é `Demo@1234`.**

| Conta | E-mail | Perfil |
|---|---|---|
| Administrador | `admin@cidadeativa.com` | Equipe da prefeitura |
| Munícipe | `maria@exemplo.com` | Munícipe |

Há também outras contas de moradores e funcionários de exemplo (por exemplo, `renato.duarte@prefeitura.exemplo.com`). A lista completa fica na seção *Dados de demonstração* do `README.md`. Você também pode criar a sua própria conta (veja [3.2](#32-criar-uma-conta)).

> Essas contas existem só para demonstração. Em um sistema de verdade, elas devem ser removidas.

### 2.3 Navegador e internet

- Use uma versão atual do **Chrome, Edge ou Firefox**.
- É preciso estar **conectado à internet** para o **mapa** aparecer, para o endereço ser preenchido automaticamente ao clicar no mapa e para as fontes carregarem. Os gráficos do Dashboard funcionam sem internet.
- O sistema se adapta ao **celular**: o menu do topo vira um menu que abre pelo botão no canto da tela.

### 2.4 O que cada tipo de visitante enxerga

| Tela | Visitante (sem conta) | Munícipe logado | Equipe |
|---|---|---|---|
| Início, Ajuda, Termos | Sim | Sim | Sim |
| Criar conta e Entrar | Sim | | |
| Registrar ocorrência, Minhas ocorrências | Pede login | Sim | Sim |
| Comunidade, Meu bairro, Obras, Avisos, Serviços, Equipamentos | Pede login | Sim | Sim |
| Menu lateral da equipe (Visão geral, Ocorrências, Pessoas, Cadastros, Cidade, Análise) | Não | Não | Sim |

Se você tentar abrir uma tela para a qual não tem permissão, o sistema leva você ao login ou mostra o aviso de que você não tem acesso.

---

## 3. Parte pública (munícipe)

### 3.1 Página inicial

A página inicial (`Início`) apresenta o sistema e leva às ações principais: o botão **Registrar problema** (abre o formulário de nova ocorrência) e o botão **Ver comunidade**. A página também traz os links para a **Ajuda** e para os **Termos e privacidade**. Quem ainda não tem conta vê no topo os botões **Criar conta** e **Entrar**.

O **menu do topo** de quem está logado tem estes itens: **Início, Comunidade, Minhas ocorrências, Meu bairro, Obras, Avisos, Serviços, Equipamentos e Ajuda**. No canto direito ficam o **sino** (notificações) e o **menu com o seu nome**, de onde você abre o *Meu perfil* e sai do sistema.

### 3.2 Criar uma conta

1. Na página inicial (ou no topo), clique em **Criar conta**.
2. Preencha os campos:

| Campo | Como preencher |
|---|---|
| **Nome completo** | Seu nome, como nos documentos |
| **E-mail** | Um e-mail seu. Ele será o seu login e **não pode ser trocado depois** |
| **CPF** | Digite os números: o sistema coloca os pontos e o traço sozinho. Ele confere os dígitos verificadores, então um CPF inventado é recusado |
| **Telefone** | Com DDD, por exemplo `(51) 99999-9999` |
| **Senha** | De **8 a 72 caracteres** |

3. Clique em **Criar conta**.
4. O sistema leva você ao login com o aviso *"Conta criada. Entre para continuar."*

**Mensagens que podem aparecer:**

| Mensagem | O que fazer |
|---|---|
| Este e-mail já está cadastrado | Use outro e-mail, ou entre com o que já existe |
| Este CPF já está cadastrado | Cada CPF tem só uma conta. Se a conta é sua, entre nela |
| CPF inválido | Confira os números digitados |
| Informe o telefone com DDD | Inclua o DDD (dois dígitos) |

Quem cria conta pelo site é sempre **munícipe**. Contas da equipe são definidas pela prefeitura (veja [4.1](#41-quem-é-da-equipe-e-o-menu-lateral)).

### 3.3 Entrar e sair

**Entrar com e-mail e senha**

1. Clique em **Entrar**.
2. Digite o **e-mail** e a **senha** e confirme.
3. Se aparecer um erro, confira o e-mail e a senha.

**Verificação em duas etapas (opcional)**

Se você ativou essa proteção no seu perfil (veja [3.13](#313-meu-perfil)), depois da senha o sistema pede um **código de 6 dígitos enviado ao seu e-mail**. Digite o código e clique em **Confirmar código**. Se o e-mail não chegou, use **Reenviar código**; para recomeçar, use **Voltar**.

> Em ambiente de demonstração, se o servidor de e-mail não estiver configurado, o código aparece no **console do servidor** (a janela do terminal onde o sistema está rodando).

**Entrar com Google ou GitHub (opcional)**

Se a prefeitura tiver configurado, a tela de login mostra os botões **Google** e **GitHub**. O e-mail da conta precisa estar verificado no provedor. Sem essa configuração, o login por e-mail e senha continua funcionando normalmente.

**Sair**

Abra o menu com o seu nome (canto superior direito) e clique em **Sair**.

### 3.4 Registrar uma ocorrência

Esta é a função principal do sistema. Para abrir, clique em **Registrar problema** (na página inicial ou em *Minhas ocorrências*). A tela tem um passo a passo na ordem abaixo.

**Passo 1. Escolha a categoria**

Aparece uma grade de cartões com o ícone e o nome de cada categoria, organizados por grupo (por exemplo, *Vias públicas*, *Iluminação*, *Drenagem*). Escolha a que **mais se parece** com o problema. A lista completa está em [3.5](#35-categorias-disponíveis).

**Passo 2. Escolha a prioridade**

| Prioridade | Use quando | Prazo de atendimento |
|---|---|---|
| **Alta** | Há **risco para as pessoas** (fio exposto, buraco enorme em rua movimentada) | **2 dias** |
| **Média** | O problema atrapalha, mas não oferece risco imediato | **5 dias** |
| **Baixa** | É um incômodo sem urgência | **10 dias** |

Ao escolher, a tela mostra *"Prazo de atendimento: X dias"*. Use a prioridade **Alta** apenas quando houver risco de verdade.

**Passo 3. Informe onde aconteceu**

| Campo | Para que serve |
|---|---|
| **Endereço** | Rua, número e o que ajudar a achar o local. É obrigatório |
| **Ponto de referência** (opcional) | Por exemplo, "em frente à padaria" |
| **Bairro** (opcional) | Ajuda a prefeitura a encaminhar e alimenta a página *Meu bairro* |
| **Mapa** | Clique no mapa para marcar o ponto exato |

No mapa:

- **Clique** no local do problema para marcar o ponto. O sistema tenta **preencher o endereço sozinho** (por meio do OpenStreetMap; precisa de internet).
- O botão **Usar minha localização** marca onde você está agora (o navegador vai pedir permissão).
- **Remover marcação** apaga o ponto, se você errou.
- Você pode aproximar e afastar o mapa com os botões **+** e **−**.

**Passo 4. Descreva o problema**

Conte o que viu, há quanto tempo acontece e se há algum risco. Quanto mais detalhes, mais rápido o atendimento. A descrição precisa ter **no mínimo 10 caracteres** e **no máximo 1000**; um contador mostra quantos você já usou.

**Passo 5. Adicione fotos (opcional)**

- Até **3 fotos**, nos formatos **JPG, PNG ou WebP**, com **até 5 MB cada**.
- Clique em **Adicionar foto** e escolha as imagens. Se uma foto passar de 5 MB, o sistema avisa o nome do arquivo.
- As fotos são **privadas**: só quem registrou a ocorrência e a equipe da prefeitura as veem.

**Passo 6. Registre**

Clique no botão **Registrar ocorrência**, no fim do formulário.

**Se já existir algo parecido**

Antes de concluir, o sistema procura ocorrências **parecidas por perto**. Se achar, mostra o aviso **"Já existe algo parecido por aqui"** com as ocorrências encontradas e duas opções:

- **Apoiar esta:** em vez de registrar de novo, você **apoia** a ocorrência existente. Isso aumenta a visibilidade dela.
- **Registrar mesmo assim:** o aviso **nunca impede** o registro. Se o seu caso é diferente, continue.

**Mensagens de validação**

| Mensagem | Significado |
|---|---|
| Escolha a categoria do problema | Falta o Passo 1 |
| Informe o endereço | Falta o endereço |
| Descreva o problema com pelo menos 10 caracteres | A descrição está curta demais |

**Limite de repetição.** Você não pode registrar a **mesma ocorrência (mesma categoria e mesmo endereço) mais de 3 vezes em 24 horas**. É uma proteção contra registros repetidos.

**Conta bloqueada.** Se a prefeitura bloqueou a sua conta, o sistema avisa até quando você não pode registrar.

**Depois de registrar**

Aparece a tela **"Ocorrência registrada"**, com o **protocolo** (por exemplo, `#URB-0042`). **Guarde o número.** A partir daí você é avisado a cada mudança, e pode acompanhar tudo em *Minhas ocorrências*.

### 3.5 Categorias disponíveis

O sistema traz **60 categorias em 12 grupos**. Escolha a mais próxima do seu problema. A equipe pode criar, editar e desativar categorias (veja [4.5](#45-cadastros-categorias-bairros-secretarias-e-equipes)).

| Grupo | Categorias |
|---|---|
| **Vias públicas** (5) | Asfalto / Buraco; Rachaduras na via; Afundamento de pista; Erosão; Pavimentação danificada |
| **Calçadas e acessibilidade** (6) | Calçada quebrada; Ausência de rampa; Desnível na calçada; Obstáculos na passagem da calçada; Piso tátil danificado; Travessia inacessível |
| **Sinalização e trânsito** (5) | Semáforo / Sinalização; Placa danificada; Placa ausente; Faixa de pedestres apagada; Sinalização inadequada |
| **Iluminação** (5) | Iluminação Pública; Poste apagado; Iluminação intermitente; Fiação exposta; Luminária danificada |
| **Drenagem** (5) | Alagamento / Bueiro; Bueiro entupido; Boca de lobo danificada; Tubulação exposta; Problemas de escoamento |
| **Limpeza urbana** (5) | Descarte Irregular; Lixo acumulado; Entulho; Terreno sujo; Falta de limpeza em espaço público |
| **Arborização** (5) | Queda de Árvore; Galhos perigosos; Necessidade de poda; Árvore obstruindo passagem; Raízes danificando calçadas |
| **Meio ambiente** (5) | Esgoto a céu aberto; Poluição de córregos; Mau cheiro; Queimada irregular; Contaminação ambiental |
| **Transporte público** (5) | Ponto de ônibus danificado; Abrigo de ônibus quebrado; Falta de acessibilidade no transporte público; Informações incorretas no ponto de ônibus; Estrutura inadequada no transporte público |
| **Espaços públicos** (5) | Praça abandonada; Banco de praça quebrado; Brinquedo de praça danificado; Academia ao ar livre danificada; Equipamento público deteriorado |
| **Saneamento** (4) | Vazamento de água; Rede de esgoto danificada; Tampa de inspeção quebrada; Vazamento em tubulação |
| **Segurança e patrimônio público** (5) | Imóvel abandonado; Estrutura com risco de desabamento; Vandalismo; Patrimônio público danificado; Situação de risco em área pública |

### 3.6 Minhas ocorrências

Abra **Minhas ocorrências** no menu. A tela lista **só as ocorrências que você registrou**.

- No topo há **filtros por status** (Todas, Aberta, Em andamento, Atrasada, Encerrada), cada um com a **quantidade** entre parênteses.
- Cada linha mostra o protocolo, a categoria, o local, a prioridade e o status.
- Clique em uma ocorrência para abrir o **detalhe** ([3.7](#37-detalhe-de-uma-ocorrência)).
- O botão **Registrar problema** leva ao formulário do [3.4](#34-registrar-uma-ocorrência).

### 3.7 Detalhe de uma ocorrência

Mostra tudo sobre uma ocorrência. Como o conteúdo é privado, **só a pessoa que registrou e a equipe** conseguem abrir.

O que aparece, de cima para baixo:

1. **Cabeçalho:** categoria, protocolo, prioridade e status, com um **acompanhamento em etapas** (Aberta, Em andamento, Encerrada).
2. **Prazo de atendimento:** uma barra mostra **quanto do prazo já foi consumido**. Quando o prazo passa, a ocorrência vira **Atrasada**.
3. **Local:** endereço e mapa com o ponto marcado.
4. **Descrição** que você escreveu.
5. **Fotos:** as que você enviou, com a possibilidade de **Adicionar foto**. A equipe pode indicar em que momento cada foto foi tirada (por exemplo, antes ou depois do atendimento).
6. **Comentários:** campo **Escrever um comentário**, *visível para você e para a prefeitura*. Use para dar mais informações ou responder a uma dúvida da equipe.
7. **Informações complementares** (veja abaixo).
8. **Avaliação do atendimento** (veja abaixo).
9. **Histórico de alterações:** botão **Mostrar** que lista *quem alterou o quê e quando*.

**Informações complementares**

Tudo aqui é **opcional**: quanto mais a prefeitura souber, melhor consegue priorizar. Nas listas de escolha, a opção padrão é *Não informar*. Os campos que aparecem dependem do **grupo da categoria**:

| Campo | O que informar |
|---|---|
| **Endereço completo** | Rua, número, complemento e ponto de referência |
| **Quando começou** | Data em que o problema começou (não pode ser no futuro) |
| **Frequência** | *Aconteceu uma vez*, *De vez em quando*, *Com frequência* ou *O tempo todo* |
| **Nível de risco** | *Baixo*, *Médio*, *Alto* ou *Crítico* |
| **Impacto na circulação** | *Nenhum*, *Parcial (passa com dificuldade)* ou *Total (não dá para passar)* |
| **Impacto nos moradores** | *Nenhum*, *Leve*, *Moderado* ou *Grave* |
| **Pessoas afetadas** | Número aproximado (só números) |
| **Imóveis atingidos** | Número aproximado (só números) |
| **Precisa interditar o local?** | Sim ou não |

Quais campos aparecem para cada grupo:

| Grupos de categoria | Campos exibidos |
|---|---|
| Vias públicas, Calçadas e acessibilidade, Sinalização e trânsito | Endereço completo, Quando começou, Frequência, Nível de risco, Impacto na circulação, Pessoas afetadas, Precisa interditar |
| Iluminação | Endereço completo, Quando começou, Frequência, Nível de risco, Impacto nos moradores |
| Limpeza urbana, Espaços públicos | Endereço completo, Quando começou, Frequência, Nível de risco, Impacto na circulação, Impacto nos moradores |
| Drenagem, Arborização, Meio ambiente, Transporte público, Saneamento, Segurança e patrimônio público | Todos os campos acima |

Você pode editar essas informações **enquanto a ocorrência não estiver encerrada**. Depois de encerrada, só a prefeitura altera. A equipe tem ainda dois campos exclusivos: **Secretaria responsável** e **Justificativa de recusa ou cancelamento**.

**Avaliação do atendimento**

Quando a ocorrência é **encerrada**, quem a registrou pode **avaliar** o atendimento: dar uma **nota de 1 a 5 estrelas** e, se quiser, escrever um **comentário** (até 500 caracteres). A avaliação é feita **uma única vez** e alimenta a nota média do Dashboard.

### 3.8 Status e prazos

| Status | Significa | Como chega aqui |
|---|---|---|
| **Aberta** | Registrada e aguardando atendimento | Quando você registra |
| **Em andamento** | A equipe começou o atendimento | A equipe altera |
| **Atrasada** | O prazo venceu e a ocorrência não foi encerrada | **Automático.** O sistema marca |
| **Encerrada** | O problema foi resolvido | A equipe encerra com uma resolução |

Prazos por prioridade: **Alta 2 dias, Média 5 dias, Baixa 10 dias**, contados a partir do registro.

**Reabertura.** Uma ocorrência encerrada só pode voltar para **Aberta**, e a equipe precisa informar uma **justificativa**. O prazo é calculado de novo.

**Mudanças permitidas pelo sistema:**

| De | Para |
|---|---|
| Aberta | Em andamento, Encerrada |
| Em andamento | Encerrada, Aberta |
| Atrasada | Em andamento (renova o prazo), Encerrada |
| Encerrada | Aberta (só com justificativa) |

### 3.9 Comunidade

A **Comunidade** mostra as ocorrências **de toda a cidade**, para você ver o que está acontecendo e **apoiar** o que também afeta você. **Os dados de quem registrou não aparecem.** Só o problema.

- No topo há **filtros por grupo de categoria** (por exemplo, *Drenagem* ou *Iluminação*). Por padrão as ocorrências **encerradas ficam ocultas**: use o botão **Incluir encerradas** (e depois **Ocultar encerradas**) para alternar.
- A tela tem um **mapa** com os pontos, coloridos pelo status (a legenda mostra Aberta, Em andamento, Atrasada e Encerrada), e uma **lista** em cartões. Clique em um ponto do mapa para ver o resumo (categoria e local).
- Em cada cartão aparecem a categoria, o status, o local, um trecho da descrição, a data e o **número de apoios**.
- **Apoiar:** o botão **Apoiar** registra que você também enfrenta aquele problema. Depois ele vira **Apoiado**, e você pode clicar de novo para retirar o apoio.

Regras:

- Você **não pode apoiar a sua própria** ocorrência.
- Você **não pode apoiar** uma ocorrência **já encerrada**.
- O botão **Ver** (que abre o detalhe) aparece **só nas suas ocorrências**. As ocorrências de outras pessoas não têm detalhe aberto, por privacidade, mas o cartão já mostra todas as informações públicas. A equipe vê o **Ver** em todas.

### 3.10 Meu bairro

A página **Meu bairro** resume o que está acontecendo **na região onde você mora**.

- Se você ainda não escolheu o bairro, aparece uma lista para **escolher um bairro**. Você também pode definir isso no [Meu perfil](#313-meu-perfil).
- A página reúne, para o bairro escolhido, estes blocos: **Avisos ativos**, **Serviços programados (próximos 30 dias)**, **Obras em andamento**, **Equipamentos públicos**, **Ocorrências em aberto**, **Resolvidas recentemente** e **Problemas que se repetem** (nos últimos dias).

### 3.11 Obras, Avisos, Serviços e Equipamentos

Estas quatro telas mostram o que a prefeitura **informa à população**.

**Obras**

Lista as obras públicas, com **busca pelo título** e **filtros por situação, bairro e secretaria**. Os status são: *Planejada, Em andamento, Concluída, Suspensa* e *Cancelada*. Clique em uma obra para ver:

- **Sobre a obra:** descrição, local, secretaria, datas de início e de previsão de conclusão.
- **Andamento:** as atualizações publicadas pela equipe.
- **Fotos** e **Documentos** da obra, quando a equipe os publica.

**Avisos**

Comunicados **ativos** para o cidadão: interdições de rua, obras que afetam o trânsito, interrupções de serviço, limpezas programadas, manutenções e emergências. Cada aviso tem **categoria**, **período de vigência** e os **bairros afetados** (quando não há bairro indicado, vale para a cidade toda). Só aparecem os avisos **vigentes**.

**Serviços**

O **catálogo de serviços públicos** (por exemplo, *Tapa-buraco* ou *Poda de árvore*). Cada cartão mostra a **descrição**, os **requisitos** e as **orientações**. O botão **Solicitar** abre a tela de [registrar ocorrência](#34-registrar-uma-ocorrência) **já com a categoria escolhida**, sem você precisar refazer nada.

**Equipamentos**

Os **equipamentos públicos** da cidade (praças, parques, escolas, unidades de saúde, pontos de ônibus, quadras, academias ao ar livre, prédios públicos e áreas de lazer). Há **filtros** por categoria, estado de conservação (*Qualquer conservação*) e bairro, e **busca por nome ou endereço**. Cada equipamento traz **endereço, horário de funcionamento, estado de conservação** (Ótimo, Bom, Regular, Ruim ou Crítico) e informações úteis.

### 3.12 Notificações

O **sino** no canto superior direito mostra um número com os avisos **não lidos**. Clique para abrir a lista de **Notificações**.

- Cada notificação indica o que mudou (por exemplo, a sua ocorrência passou a *Em andamento*) e leva à ocorrência.
- No topo, os filtros **Todas** e **Não lidas** (com a contagem) e o botão **Marcar todas como lidas**.
- Você é avisado, entre outras coisas, quando a ocorrência **muda de status**, quando **fica atrasada**, quando é **encerrada** e quando a prefeitura **escreve um comentário**.

Você escolhe o que quer receber em [Meu perfil](#313-meu-perfil).

### 3.13 Meu perfil

Abra o menu com o seu nome e clique em **Meu perfil**. A tela tem quatro blocos.

**Dados cadastrais**

- **Nome completo** e **Telefone** podem ser alterados. Clique em **Salvar alterações**.
- **E-mail** e **CPF** aparecem como **somente leitura**: só a prefeitura pode corrigi-los.
- Se a prefeitura já cadastrou bairros, aparece também o campo **Meu bairro** (opcional), usado na página *Meu bairro*.

**Notificações**

Ligue ou desligue cada tipo de aviso:

| Opção | Quando avisa |
|---|---|
| **Mudança de status** | Quando sua ocorrência muda de situação ou fica atrasada |
| **Equipe designada** | Quando a prefeitura encaminha sua ocorrência para uma equipe |
| **Comentários da prefeitura** | Quando a prefeitura escreve uma observação na sua ocorrência |
| **Ocorrência concluída** | Quando sua ocorrência é encerrada |
| **Ocorrências perto de mim** | Quando alguém registra uma ocorrência perto do seu ponto de referência |
| **Receber também por e-mail** | Envia uma cópia dos avisos para o seu e-mail (só funciona se a prefeitura configurou o servidor de e-mail) |

Para **Ocorrências perto de mim**, defina o seu **ponto de referência** com **Usar minha localização atual** (ou **Remover o ponto**) e o **raio**, de **0,1 a 20 km**. Clique em **Salvar preferências**.

**Segurança**

Ative a **verificação em duas etapas**: ela pede um código enviado ao seu e-mail sempre que você entra. Clique em **Ativar** e confirme com o código; use **Cancelar** para desistir ou desativar.

**Excluir minha conta**

Você só pode excluir a conta se **nunca registrou ocorrências**: o histórico da cidade é preservado. Quem já registrou precisa pedir à prefeitura.

### 3.14 Ajuda e Termos

- **Ajuda:** perguntas frequentes (como registrar, como acompanhar, o que significam os status, como funcionam os apoios, quem vê as suas fotos etc.).
- **Termos e privacidade:** explica como os dados são usados. Em resumo: as **fotos** de uma ocorrência só podem ser vistas por quem a registrou e pela equipe, e a Comunidade nunca mostra quem registrou.

---

## 4. Parte administrativa (equipe)

### 4.1 Quem é da equipe e o menu lateral

Quem é da equipe é definido pela prefeitura. No sistema, é a lista de e-mails de administradores do arquivo de configuração (`app.admins`, em `application.properties`). Na demonstração, a conta é `admin@cidadeativa.com`. **Não existe cadastro de administrador pela tela:** a conta precisa existir (criada em *Criar conta*) e estar nessa lista.

Quem é da equipe vê um **menu lateral** à esquerda, com a lista de itens que rola quando a tela é baixa:

| Grupo | Itens |
|---|---|
| (sem título) | **Visão geral**, **Ocorrências**, **Pessoas** |
| **Cadastros** | Categorias, Bairros, Secretarias, Equipes |
| **Cidade** | Obras, Equipamentos, Programação, Avisos, Serviços, Infraestrutura, Fiscalizações, Documentos, Materiais |
| **Análise** | Relatórios, Dashboard |

No canto superior direito ficam o **sino** de notificações e o menu da conta.

### 4.2 Visão geral

A tela inicial da equipe: **a situação das ocorrências da cidade neste momento**.

- **Cartões** com o total e a quantidade por status (Abertas, Em andamento, Atrasadas, Encerradas), com a porcentagem de cada um.
- **Barras por categoria**, para ver onde estão os problemas.
- **Ocorrências abertas recentes**, com atalho para cada uma.
- **Mapa** com os pontos das ocorrências abertas.
- O botão **Ver todas as ocorrências** leva à lista completa.

### 4.3 Ocorrências

**A lista**

Em **Ocorrências** você vê **todas** as ocorrências da cidade.

- **Busca:** por protocolo, endereço ou nome.
- **Filtros:** status, categoria e prioridade.
- **Colunas:** protocolo, ocorrência (categoria e local), prioridade, status, prazo e responsável.
- **Paginação:** botões **Anterior** e **Próxima**.
- **Iniciar atendimento** (atalho nas ocorrências *Abertas* ou *Atrasadas*): pergunta o **responsável pelo atendimento** (já vem preenchido com o seu nome) e muda a ocorrência para **Em andamento**.

**O detalhe (painel da equipe)**

Clique em uma ocorrência. Além de tudo o que o munícipe vê ([3.7](#37-detalhe-de-uma-ocorrência)), a equipe tem um painel de gestão:

| Campo | Como usar |
|---|---|
| **Status** | Escolha o novo status e salve. Só são aceitas as mudanças do quadro de [3.8](#38-status-e-prazos); se escolher outra, o sistema avisa *"Não é possível mudar de X para Y"* |
| **Responsável** | Nome de quem está cuidando. Pode ser alterado sem mudar o status |
| **Resolução** | Aparece ao **encerrar** e é obrigatória. Descreva o que foi feito: o munícipe lê isso |

**Reabrir uma ocorrência encerrada**

Em uma ocorrência **Encerrada** aparece o bloco de reabertura. Escreva a **Justificativa da reabertura** (obrigatória) e clique em **Reabrir ocorrência**. Confirme. O status volta para *Aberta* e o prazo é recalculado.

**Fotos, comentários e informações complementares**

- **Fotos:** a equipe também pode adicionar fotos e indicar o **momento** (antes ou depois do atendimento).
- **Comentários:** o que a equipe escreve aparece para o munícipe e gera notificação para ele.
- **Informações complementares:** a equipe edita sempre, inclusive depois de encerrada, e tem os campos exclusivos **Secretaria responsável** e **Justificativa de recusa ou cancelamento**.
- **Histórico de alterações:** mostra quem mudou cada informação e quando.

**Atraso automático**

Você não precisa marcar nada como atrasado: o sistema faz isso sozinho (a cada 5 minutos e sempre que a lista é consultada), notifica o munícipe e registra na linha do tempo. Ao voltar de *Atrasada* para *Em andamento*, o prazo é **renovado**.

### 4.4 Pessoas

Em **Pessoas** a equipe gerencia as contas dos munícipes.

- **Busca** por nome ou e-mail.
- **Colunas:** nome, data de cadastro, quantidade de ocorrências e situação da conta.
- **Bloquear:** impede a pessoa de registrar ocorrências durante um período. Escolha **1, 7, 30 ou 90 dias** e confirme. A pessoa vê o aviso com a data em que o bloqueio termina.
- **Desbloquear:** libera a conta antes do fim do prazo.
- **Excluir:** só é possível para quem **não tem ocorrências**. Quem tem histórico não pode ser excluído.

### 4.5 Cadastros: Categorias, Bairros, Secretarias e Equipes

Todos seguem o mesmo padrão: uma **tabela**, um botão **Novo** (ou **Nova**) que abre um formulário, e ações **Editar**, **Ativar/Desativar** e **Excluir** em cada linha.

> **Regra geral de exclusão:** o sistema **só deixa excluir o que não está em uso**. Se já houver ocorrências ligadas, **desative** em vez de excluir. O item some das listas de escolha, mas o histórico fica preservado.

**Categorias**

- A tabela mostra nome, situação e a quantidade de ocorrências.
- Campos: **Nome da categoria**, **Grupo** (opcional; define quais *informações complementares* aparecem, veja [3.7](#37-detalhe-de-uma-ocorrência)) e **Ícone**.
- Desative uma categoria que a prefeitura não atende. Ela deixa de aparecer para os munícipes.
- O sistema já traz as 60 categorias de [3.5](#35-categorias-disponíveis).

**Bairros**

- Campos: **Nome do bairro**, **Região administrativa**, **Limites ou referências**, **Descrição**, **Informações para os moradores** e **Latitude/Longitude do ponto central** (usados no mapa).
- A tabela mostra nome, região, situação e a quantidade de ocorrências.
- Um bairro **inativo** deixa de aparecer nas listas de escolha.

**Secretarias**

- Campos: **Nome da secretaria**, **Sigla**, **Responsável**, **E-mail institucional**, **Telefone**, **Descrição** e as **Categorias de ocorrência atendidas**.
- A secretaria é usada em obras, equipamentos, programação, avisos e nas informações complementares de uma ocorrência.

**Equipes**

- A tela se chama **Equipes e avaliação**: mostra as equipes que atendem as ocorrências, quem faz parte de cada uma e **o que os moradores acham do atendimento**. A tabela traz equipe, especialidades, funcionários, ocorrências **em aberto** e situação.
- Campos da equipe: **Nome da equipe**, **Descrição** e **Especialidades**.
- **Adicionar funcionário:** informe o **e-mail da conta** de uma pessoa já cadastrada e o **cargo** (por exemplo, Engenheiro, Encarregado, Eletricista). Dá para **editar** o funcionário depois.
- Uma equipe pode ser **ativada** ou **desativada**.

### 4.6 Cidade: Obras, Equipamentos, Programação, Avisos e Serviços

São as telas com que a prefeitura **informa a população**. O que for marcado como **público** aparece nas telas do munícipe.

**Obras**

- Campos: **Título**, **Descrição**, **Status inicial**, **Bairro**, **Endereço**, **Secretaria**, **Equipe**, **Data de início**, **Previsão de conclusão** e se é **pública**.
- A previsão não pode ser anterior à data de início.
- **Status:** Planejada, Em andamento, Concluída, Suspensa e Cancelada. Obras **concluídas** ou **canceladas** não recebem novas atualizações.
- **Registrar atualização:** na página da obra, escreva um texto de andamento (por exemplo, *Equipe mobilizada, início da fresagem*) e, se for o caso, informe o **novo status**. O campo **Quem pode ver** define se a atualização aparece para **Moradores e equipe** ou **Só a equipe**.
- A página da obra marca **Prazo vencido** quando a previsão passou e **Não pública** quando a obra é só da equipe.
- **Enviar foto ou documento:** anexe imagens e arquivos à obra.

**Equipamentos**

- Campos: **Nome**, **Categoria** (Praça, Parque, Escola, Unidade de saúde, Ponto de ônibus, Quadra esportiva, Academia ao ar livre, Prédio público, Área de lazer ou Outro), **Endereço**, **Bairro**, **Localização no mapa**, **Estado de conservação** (Ótimo, Bom, Regular, Ruim ou Crítico), **Horário de funcionamento**, **Informações** e **Secretaria**.

**Programação**

O calendário de manutenção que a prefeitura divulga.

- Campos: **Título**, **Tipo** (Poda, Limpeza, Manutenção de vias, Manutenção de praças, Inspeção ou Outro), **Descrição**, **Responsável**, **Equipe**, **Secretaria**, **Bairro**, **Local**, **Data prevista**, **Prazo**, **Prioridade**, **Observações** e se é **pública**.
- **Situação:** Programada, Em andamento, Concluída e Cancelada. Ao concluir, o sistema registra a data de conclusão.
- A tela tem uma visão de **calendário do mês** e uma **listagem**.
- Uma atividade **Programada** cujo **prazo já passou** aparece destacada como atrasada.

**Avisos**

- Campos: **Título**, **Descrição**, **Categoria** (Obras, Interdição de rua, Trânsito, Interrupção de serviço, Limpeza programada, Manutenção, Emergência ou Geral), **Início**, **Fim**, **Bairros afetados** (vazio significa a cidade toda), **Secretaria**, **Obra** e **Serviço** relacionados.
- **Publicar / Despublicar:** só aviso publicado aparece para o munícipe.
- **Situação automática**, calculada pelas datas:

| Situação | Quando |
|---|---|
| **Rascunho** | Ainda não foi publicado |
| **Agendado** | Publicado, com início no futuro |
| **Vigente** | Publicado e dentro do período |
| **Encerrado** | O fim já passou |

**Serviços**

O catálogo exibido ao munícipe em *Serviços*.

- Campos: **Nome do serviço**, **Descrição**, **Requisitos**, **Informações necessárias**, **Orientações**, **Categoria da ocorrência** (a que será escolhida quando o munícipe clicar em *Solicitar*), **Grupo de categorias a destacar** e **Secretaria responsável**.
- Dá para **ativar** e **desativar** cada serviço. Use **Novo serviço** para cadastrar.

### 4.7 Infraestrutura, Fiscalizações, Documentos e Materiais

**Infraestrutura**

O cadastro dos **elementos da cidade** que recebem manutenção.

- Campos: **Tipo** (Poste de iluminação, Bueiro, Trecho de via, Calçada, Praça, Ponto de ônibus, Área pública ou Equipamento municipal), **Descrição**, **Endereço**, **Bairro**, **Localização no mapa** e **Estado de conservação**.
- O **código** de cada elemento é **gerado sozinho** a partir do tipo.
- **Intervenções:** em cada elemento, registre o que foi feito: **Manutenção, Reparo, Inspeção ou Substituição**, com **data**, **descrição**, **equipe** e, se houver, a **obra** ou a **ocorrência** relacionada.
- **Ligar uma ocorrência ao elemento:** assim o histórico do problema fica junto ao do equipamento.

**Fiscalizações**

Vistorias feitas pela equipe de fiscalização.

- Campos: **Data e hora**, **Local**, **Bairro**, **Tipo** (Obra irregular, Terreno sem limpeza, Ocupação indevida, Calçada irregular, Descarte irregular, Poluição sonora ou Outra), **Descrição** e **Fiscal**.
- **Resultado:**

| Resultado | Significado |
|---|---|
| **Pendente** | Vistoria registrada, ainda sem conclusão |
| **Regular** | Nada de errado foi encontrado |
| **Irregular** | Há irregularidade. **Exige** providência e **prazo de regularização** |
| **Regularizada** | A irregularidade foi corrigida |

- **Providências:** anote cada ação tomada (por exemplo, "notificação entregue ao responsável"). Dá para registrar várias.
- Fiscalizações **Regular** e **Regularizada** ficam **concluídas** e não aceitam novas alterações.
- Uma fiscalização pode ser **ligada a uma ocorrência**.

**Documentos**

A tela **Documentos e laudos** reúne **todos os documentos anexados** a equipamentos, obras, infraestruturas e vistorias, num só lugar. A tabela mostra **Documento, Tipo, Anexado a, Enviado por e Data**, e há busca **pelo título** e por quem enviou.

- Os arquivos são enviados dentro de cada registro (obra, equipamento, infraestrutura ou fiscalização), no botão **Enviar foto ou documento**: escolha o **arquivo**, a **categoria**, um **título** e se é **público** ou só da equipe.
- O sistema aceita **PDF, JPG e PNG** e confere o tipo **pelo conteúdo** do arquivo, e não só pela extensão.
- Só arquivos marcados como **públicos** aparecem para os munícipes.

**Materiais**

Controle dos **materiais usados** em obras e intervenções.

- Campos do lançamento: **Material ou recurso**, **Quantidade**, **Unidade**, **Custo unitário (R$)**, **Data de utilização**, **Obra** *ou* **Número da intervenção**, **Equipe** e **Observações**. O **custo total** é calculado pelo sistema.
- A tabela mostra Material, Quantidade, Custo unitário, Custo total, Data e Vínculo. Dá para **editar** ou **excluir** um lançamento.
- A consulta tem **busca pelo nome do material** e filtros (obra, bairro, equipe e período), e mostra o **total de custo** do que está filtrado.

### 4.8 Relatórios e Dashboard

Os dois ficam no grupo **Análise** do menu lateral e usam os mesmos números.

**Dashboard**

Uma **visão de gráficos** da situação das ocorrências.

- **Filtros:** período de abertura (**de** e **até**), **Bairro**, **Categoria** e **Equipe**. Clique em **Aplicar** (ou apenas mude o filtro) e em **Limpar** para voltar ao início.
- **8 indicadores:** Registradas, Abertas, Em andamento, Atrasadas, Encerradas, Taxa de resolução, **Tempo médio de resolução** (em dias) e **Avaliação média**.
- **6 gráficos:** rosca por **status**, barras por **prioridade**, barras por **categoria** e por **bairro**, barras por **equipe** (total e encerradas) e **linha mensal** (abertas e encerradas nos últimos 6 meses).
- Se o filtro não tiver nenhuma ocorrência, aparece *"Nenhuma ocorrência neste filtro."*

**Relatórios**

Um **relatório** completo para consultar, imprimir ou exportar.

1. **Filtros:** período (últimos 30 dias, 90 dias, 6 meses, 12 meses, todo o período ou **datas personalizadas**), **Bairro**, **Categoria** e **Equipe**. O botão **Limpar filtros** volta ao padrão.
2. **Resumo do período:** um texto escrito automaticamente com os principais números (total, taxa de resolução, tempo médio, atrasadas, categoria e bairro mais frequentes, equipe que mais encerrou e avaliação média).
3. **8 indicadores**, com a **comparação com o período anterior** de mesma duração (por exemplo, *"▲ +12% vs. período anterior"*).
4. **Painéis:** por status, por prioridade, por categoria, por bairro, por equipe (com a taxa de resolução) e a série dos últimos 6 meses.
5. **Ocorrências que exigem atenção:** as **atrasadas** e as de **prioridade alta ainda em aberto**, com link para cada uma (até 10 na tela).

**Exportar e imprimir**

| Botão | O que faz |
|---|---|
| **Exportar Excel** | Baixa um arquivo `.xlsx` com várias abas (resumo, status, prioridade, categoria, bairro e o detalhamento das ocorrências) |
| **Exportar PDF** | Baixa um PDF com o relatório detalhado das ocorrências |
| **Imprimir** | Abre a impressão do navegador. O menu e os botões somem da página impressa |

Tanto o Excel quanto o PDF usam **exatamente os filtros** escolhidos na tela. Enquanto o arquivo é gerado, o botão mostra *"Gerando…"*.

### 4.9 Registros relacionados

Na tela de uma ocorrência, obra, infraestrutura ou fiscalização, a equipe pode abrir **Registros relacionados**: uma tela que mostra **tudo o que está ligado** àquele registro (ocorrências, obras, intervenções, fiscalizações etc.), em grupos, com um resumo e a quantidade de itens. Quando não há nada ligado, aparece *"Nada ligado por aqui."*. Serve para entender o contexto completo de um problema antes de decidir.

---

## 5. Regras que o sistema aplica sozinho

Você não precisa fazer nada para essas regras funcionarem: elas são aplicadas pelo sistema.

| # | Regra | Como funciona |
|---|---|---|
| **RN1** | **Reabertura exige justificativa** | Uma ocorrência encerrada só pode voltar para *Aberta*, e é obrigatório explicar o motivo. O prazo é recalculado |
| **RN2** | **Limite de repetições** | A mesma pessoa não pode registrar a **mesma ocorrência** (mesma categoria e mesmo endereço) **mais de 3 vezes em 24 horas** |
| **RN3** | **Prazo calculado pelo sistema** | O prazo nunca é digitado: é calculado pela prioridade (**Alta 2 dias, Média 5, Baixa 10**) |
| **RN4** | **Atraso automático** | Ocorrência *Aberta* ou *Em andamento* com o prazo vencido vira **Atrasada** sozinha, e o munícipe e a equipe são avisados |

Outras regras:

- **Mudanças de status** só seguem o caminho permitido ([3.8](#38-status-e-prazos)). *Atrasada* nunca é escolhida à mão.
- **Conta bloqueada** não registra ocorrências até o fim do período.
- **E-mail da conta** não pode ser trocado. A **senha** só é trocada pela própria pessoa.
- **Apoio:** não vale na própria ocorrência nem em ocorrência encerrada.
- **Exclusões:** não se exclui o que está em uso (pessoa com ocorrências, categoria ou bairro em uso, problema com solicitações).
- **Privacidade:** o detalhe e as **fotos** de uma ocorrência só são vistos por quem a registrou e pela equipe. A Comunidade não mostra quem registrou.

---

## 6. Problemas comuns e soluções

| Problema | O que fazer |
|---|---|
| **O mapa não aparece** ou fica cinza | Confira a **conexão com a internet**: o mapa depende dela. Recarregue a página |
| **O endereço não é preenchido** ao clicar no mapa | Também depende da internet. Você pode digitar o endereço à mão |
| **"Você não tem acesso"** ao abrir uma ocorrência | Só a **pessoa que registrou** e a **equipe** abrem o detalhe. É uma regra de privacidade |
| **Não aparece o botão "Ver"** na Comunidade | É o esperado nas ocorrências de outras pessoas. O cartão já mostra as informações públicas |
| **Não consigo registrar** e aparece um aviso de **bloqueio** | A conta foi bloqueada pela prefeitura. O aviso informa até quando |
| **"Este e-mail" ou "Este CPF já está cadastrado"** | Já existe uma conta. Entre nela em vez de criar outra |
| **Não consigo trocar o e-mail ou o CPF** | Só a prefeitura corrige esses dados |
| **O código de duas etapas não chegou** | Use **Reenviar código**. Em demonstração, o código aparece no console do servidor |
| **Não consigo excluir a minha conta** | Quem já registrou ocorrências não pode excluí-la; fale com a prefeitura |
| **A foto não foi aceita** | Use JPG, PNG ou WebP de até **5 MB**, no máximo **3 fotos** no registro |
| **O arquivo exportado não baixou** | Confira se o navegador não bloqueou o download. Tente de novo |
| **Os gráficos não aparecem no Dashboard** | O sistema mostra os indicadores e um aviso. Recarregue a página (Ctrl+F5) |
| **Fiz uma mudança e a tela parece antiga** | Atualize com **Ctrl+F5** para limpar o cache do navegador |

---

## 7. Roteiro para apresentar o sistema

Uma sugestão de demonstração em cerca de **8 minutos**, que mostra os dois lados:

1. **(30 s) Início:** abra `http://localhost:8080/` e explique, em uma frase, o objetivo do sistema.
2. **(1 min) Criar conta e entrar:** crie uma conta nova (ou use `maria@exemplo.com`, senha `Demo@1234`).
3. **(2 min) Registrar uma ocorrência:** escolha uma categoria, a prioridade Alta, clique no mapa para marcar o local, descreva e envie uma foto. Mostre a tela com o **protocolo** e o **prazo de 2 dias** (RN3).
4. **(1 min) Comunidade:** mostre o mapa e os cartões, e **apoie** a ocorrência de outra pessoa.
5. **(30 s) Meu bairro e Obras/Avisos:** mostre o que a prefeitura informa à cidade.
6. **(1 min) Trocar para a equipe:** saia e entre como `admin@cidadeativa.com`. Mostre a **Visão geral**.
7. **(1,5 min) Atender a ocorrência:** em **Ocorrências**, abra a que você criou, clique em **Iniciar atendimento**, depois **encerre** com uma resolução. Tente reabrir **sem justificativa** para mostrar a RN1.
8. **(1 min) Análise:** abra o **Dashboard** (gráficos e filtros) e os **Relatórios**, clicando em **Exportar Excel** e **Exportar PDF**.
9. **(30 s) Volte como munícipe:** veja a notificação da mudança de status e **avalie** o atendimento.

---

## 8. Glossário

| Termo | Significado |
|---|---|
| **Ocorrência** | Problema registrado por um morador. O mesmo que *solicitação* |
| **Protocolo** | Número da ocorrência, no formato `#URB-0001` |
| **Categoria** | Tipo de problema (60 no total, em 12 grupos) |
| **Grupo** | Conjunto de categorias parecidas (por exemplo, *Drenagem*) |
| **Prioridade** | Alta, Média ou Baixa. Define o prazo |
| **Prazo** | Data limite de atendimento, calculada pelo sistema |
| **Status** | Aberta, Em andamento, Atrasada ou Encerrada |
| **Apoio** | Manifestação de que você também enfrenta o problema de outra pessoa |
| **Resolução** | Texto em que a equipe descreve o que foi feito ao encerrar |
| **Responsável** | Pessoa que cuida do atendimento de uma ocorrência |
| **Equipe** | Grupo de funcionários que executa o atendimento |
| **Secretaria** | Órgão da prefeitura responsável por uma área |
| **Obra** | Intervenção maior e planejada, com início, andamento e previsão de fim |
| **Equipamento público** | Local mantido pela prefeitura (praça, escola, unidade de saúde etc.) |
| **Infraestrutura** | Elementos da cidade que recebem manutenção (poste, bueiro, trecho de via etc.) |
| **Intervenção** | Registro de uma manutenção, reparo, inspeção ou substituição feita em um elemento |
| **Fiscalização** | Vistoria da equipe para verificar o cumprimento de normas |
| **Providência** | Ação tomada depois de uma fiscalização |
| **Verificação em duas etapas** | Proteção extra: um código enviado ao e-mail, além da senha |
| **Bloqueio** | Suspensão temporária da permissão de registrar ocorrências |
