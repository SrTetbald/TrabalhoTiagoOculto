# Mapa Completo de Arquivos e Componentes — SGHA

Este documento explica **o que faz** e **como se comporta** cada arquivo dentro de `raiz/`. Use como consulta rápida quando o professor abrir qualquer arquivo na tela.

---

## Visão Geral do Fluxo MVC

```
[Navegador / JSP (View)]
        │  HTTP GET / POST
        ▼
[Servlets (Controller)]  ── usa ──▶  [DAOs (Acesso a Dados)]  ── JPA/Hibernate ──▶  [MySQL (sgha)]
        │                                      │
        └──────── instancia / chama ───────────▼
                                    [Entidades & Enums (Model)]
                                    (regras de negócio + estado)
```

1. A **View** (`*.jsp`) envia requisições via `<form>` ou `<a href>` e apenas exibe dados usando **EL (`${...}`)** e **JSTL (`<c:if>`, `<c:forEach>`, `<c:choose>`)**, sem blocos `<% ... %>`.
2. O **Controller** (`*Servlet.java`) lê parâmetros da requisição, valida sessão, abre o DAO, chama métodos do **Model** ou do **DAO**, coloca resultados no `request` ou `session` e despacha (`forward` ou `sendRedirect`).
3. O **Model** (`br.ufrrj.si.web2.model`) contém os POJOs mapeados com anotações JPA (`jakarta.persistence.*`) e as regras de domínio (máquina de estados, cálculo de horas, vigência de mandato, visibilidade de perfil).
4. O **DAO** (`br.ufrrj.si.web2.dao`) encapsula o `EntityManager` e as consultas JPQL no banco MySQL.

---

## 1. Build, Configuração e Banco de Dados

### `raiz/settings.gradle`
- **O que faz:** Define o nome raiz do projeto Gradle: `rootProject.name = 'SGHA'`.

### `raiz/build.gradle`
- **O que faz:** Configura a compilação Java 17 (UTF-8), empacotamento `.war` e integração com Eclipse WTP.
- **Como se comporta:**
  - `plugins { id 'java'; id 'war'; id 'eclipse-wtp' }` — permite gerar `build/libs/SGHA.war` (`archiveFileName = 'SGHA.war'`) e configurar o context path `SGHA` no Eclipse/Tomcat (`jst.web` 6.0 / `java` 17).
  - `providedCompile` (`jakarta.servlet-api:6.0.0`, `jakarta.servlet.jsp-api:3.1.1`, `jakarta.el-api:5.0.0`): usadas só na compilação; **não vão dentro do `.war`** porque o Tomcat 10.1 já as fornece em tempo de execução (evita conflito de classes).
  - `implementation`: empacota no `.war` (`WEB-INF/lib`) o **JSTL 3.0**, **Hibernate ORM 6.6.4.Final** e **mysql-connector-j 8.3.0** (excluindo `jakarta.el-api`, `jakarta.servlet-api` e `protobuf-java` para evitar conflitos e peso extra).
  - Task `rodarTeste`: executa `br.ufrrj.si.web2.util.TesteDominioSGHA` via `./gradlew rodarTeste`.

### `raiz/src/main/resources/META-INF/persistence.xml`
- **O que faz:** Configura o JPA/Hibernate para a unidade de persistência chamada `"sgha"` (`transaction-type="RESOURCE_LOCAL"`).
- **Como se comporta:**
  - Lista as 5 entidades: `Discente`, `Solicitacao`, `HistoricoStatus`, `MembroComissao` e `AtuacaoComissao`.
  - Conecta via JDBC em `jdbc:mysql://localhost:3306/sgha?createDatabaseIfNotExist=true...` com usuário `root` e senha vazia `""`.
  - `hibernate.hbm2ddl.auto = update`: ao subir a aplicação ou rodar o `main`, o Hibernate cria/atualiza automaticamente as 5 tabelas no MySQL (`discentes`, `solicitacoes`, `historico_status`, `membros_comissao`, `atuacoes_comissao`).
  - `hibernate.show_sql = true`: imprime o SQL gerado no console do servidor/terminal.

### `raiz/src/main/resources/dados_iniciais.sql`
- **O que faz:** Script SQL opcional com os `INSERT` dos 6 usuários da comissão e suas 6 atuações (`cmendes`, `apatricia`, `rmarques`, `tfranca`, `msecretaria` e `hsouza` com validade expirada).
- **Como se comporta:** Pode ser rodado no MySQL/phpMyAdmin, mas não é obrigatório porque `MembroComissaoDAO.popularMembrosSeVazio()` já insere esses registros automaticamente no primeiro login da comissão se a tabela estiver vazia.

### `raiz/src/main/webapp/WEB-INF/web.xml`
- **O que faz:** Descritor da aplicação web (Servlet 6.0).
- **Como se comporta:**
  - Define `index.jsp` em `<welcome-file-list>`.
  - Define `<session-config><session-timeout>2</session-timeout></session-config>`: qualquer sessão (`HttpSession`) sem requisições por **2 minutos** é invalidada automaticamente pelo Tomcat.

---

## 2. Camada Model (`br.ufrrj.si.web2.model`)

### `TipoHoras.java` (Enum)
- **O que faz:** Representa as 3 categorias de horas / comissões destino: `EXTENSAO`, `COMPLEMENTAR`, `ESTAGIO`, cada uma com uma `descricao` legível.

### `StatusSolicitacao.java` (Enum + Máquina de Estados)
- **O que faz:** Define todos os 10 estados possíveis da solicitação (`CRIADA`, `ENVIADA`, `PARECER_PENDENTE`, `AVALIADA`, `ACEITA`, `RECURSO`, `AVALIADA_APOS_RECURSO`, `RECURSO_COLEGIADO`, `CANCELADA`, `CONCLUIDO`).
- **Como se comporta (`podeMudarPara(StatusSolicitacao novoStatus)`):**
  - Centraliza em um único método quais transições são válidas:
    - `CRIADA` → `ENVIADA` ou `CANCELADA`
    - `ENVIADA` / `PARECER_PENDENTE` → `AVALIADA` ou `CANCELADA`
    - `AVALIADA` → `ACEITA`, `CONCLUIDO`, `RECURSO` ou `CANCELADA`
    - `ACEITA` → `CONCLUIDO`
    - `RECURSO` → `AVALIADA_APOS_RECURSO` ou `CANCELADA`
    - `AVALIADA_APOS_RECURSO` → `ACEITA`, `CONCLUIDO`, `RECURSO_COLEGIADO` ou `CANCELADA`
    - `RECURSO_COLEGIADO` → `CONCLUIDO` ou `CANCELADA`
    - `CANCELADA` → retorna `true` (a restrição de que só o Coordenador restaura para o status anterior é validada na classe `Solicitacao`)
    - `CONCLUIDO` → apenas `CANCELADA` (cancelamento administrativo pelo Coordenador).

### `Discente.java` (`@Entity`, tabela `discentes`)
- **O que faz:** Representa o aluno.
- **Atributos principais:** `id`, `nomeCompleto`, `matricula` (`unique = true`), `solicitacoes` (`@OneToMany(mappedBy = "discente", cascade = CascadeType.ALL, fetch = FetchType.EAGER)`).
- **Como se comporta:**
  - `calcularHorasPorTipo(TipoHoras tipo)`: percorre `solicitacoes` e soma `horasConcedidas` **apenas** das solicitações que estejam com `status == CONCLUIDO`.
  - `getHorasExtensao()`, `getHorasComplementar()`, `getHorasEstagio()`: getters convenientes usados diretamente via EL em `discente.jsp` (`${discenteLogado.horasExtensao}`).

### `MembroComissao.java` (`@Entity`, tabela `membros_comissao`)
- **O que faz:** Representa uma pessoa cadastrada para atuar em comissões, coordenação ou secretaria.
- **Atributos principais:** `id`, `username` (`unique = true`), `senha`, `nomeCompleto`, `dataCriacaoCadastro`, `atuacoes` (`@OneToMany(mappedBy = "membro", cascade = CascadeType.ALL, fetch = FetchType.EAGER)`).
- **Como se comporta:**
  - Um mesmo membro pode ter várias `AtuacaoComissao` ao longo da carreira (histórico de mandatos).
  - `getAtuacaoVigente()`: percorre `atuacoes` e devolve a primeira cujo `isVigenteHoje()` é `true`, ou `null` se todas estiverem inativas/expiradas.

### `AtuacaoComissao.java` (`@Entity`, tabela `atuacoes_comissao`)
- **O que faz:** Representa um mandato específico de um `MembroComissao` com perfil e período de validade.
- **Enum interno `PerfilComissao`:** `COMISSAO_EXTENSAO`, `COMISSAO_COMPLEMENTAR`, `COMISSAO_ESTAGIO`, `COORDENADOR`, `SECRETARIO`.
- **Atributos principais:** `id`, `membro` (`@ManyToOne`), `perfil` (`@Enumerated(EnumType.STRING)`), `dataInicio`, `dataValidade` (se `null`, mandato em aberto), `ativo` (boolean para revogação manual imediata).
- **Como se comporta:**
  - `isVigenteHoje()`: exige `ativo == true`, hoje >= `dataInicio` e (`dataValidade == null` ou hoje <= `dataValidade`).
  - `podeVerTipoHoras(TipoHoras tipo)`: retorna `true` para tudo se for `COORDENADOR` ou `SECRETARIO`; para comissões específicas, retorna `true` apenas quando `perfil` bate com o `TipoHoras` correspondente.

### `Solicitacao.java` (`@Entity`, tabela `solicitacoes`)
- **O que faz:** Entidade central do sistema. Guarda o pedido de horas do discente, o caminho do arquivo, os pareceres e a lista de auditoria.
- **Atributos principais:**
  - `discente` (`@ManyToOne`, FK `discente_id`), `nomeDocumento`, `caminhoArquivoComprovante`, `tipoHoras`.
  - `horasSolicitadas`, `horasConcedidas`.
  - `observacaoDiscente`, `observacaoParecerPublico` (visível ao aluno), `observacaoAdministrativa` (oculta do aluno).
  - `status` (padrão `CRIADA`) e `statusAnteriorAoCancelamento` (para restaurar se o Coordenador desfizer um cancelamento).
  - `historicos` (`@OneToMany(mappedBy = "solicitacao", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)` ordenado por `dataRegistro DESC`).
- **Como se comporta (regras de negócio principais):**
  - `atualizarStatusPorDiscente(novoStatus, justificativa)`:
    - Na criação inicial (`CRIADA` sem histórico), grava o primeiro `HistoricoStatus`.
    - Bloqueia alterações se já estiver `CANCELADA` ou `CONCLUIDO`.
    - Impede que o discente defina status exclusivos da comissão (`AVALIADA`, `AVALIADA_APOS_RECURSO`, `PARECER_PENDENTE`).
    - Valida `this.status.podeMudarPara(novoStatus)` (lança `IllegalStateException` se inválido).
    - Se for para `CANCELADA`, salva o status atual em `statusAnteriorAoCancelamento`.
    - Grava `HistoricoStatus` com o nome do discente.
    - **Regra especial:** quando `novoStatus == ACEITA`, muda automaticamente o status para `CONCLUIDO` e grava um segundo `HistoricoStatus` ("Processo finalizado após aceite do discente.").
  - `atualizarStatusPorComissao(novoStatus, justificativa, atuacao)`:
    - Exige `atuacao != null && atuacao.isVigenteHoje()`.
    - Bloqueia `SECRETARIO` (somente consulta).
    - Se o status atual for `CANCELADA`, **só `COORDENADOR`** pode restaurar.
    - Se estiver em `RECURSO_COLEGIADO` ou `CONCLUIDO`, **só `COORDENADOR`** pode decidir/cancelar administrativamente.
    - Verifica `atuacao.podeVerTipoHoras(this.tipoHoras)` e `this.status.podeMudarPara(novoStatus)`.
    - Atualiza status, salva `statusAnteriorAoCancelamento` se for cancelamento, e cria `HistoricoStatus` vinculado à `atuacao` (gravando nome + perfil daquele momento).

### `HistoricoStatus.java` (`@Entity`, tabela `historico_status`)
- **O que faz:** Registro imutável da trilha de auditoria de cada mudança de status.
- **Atributos principais:** `id`, `solicitacao` (`@ManyToOne`), `status`, `observacaoOuParecer`, `atuacaoResponsavel` (`@ManyToOne`, `null` quando a ação foi do discente), `alteradoPor` (String formatada), `dataRegistro`.
- **Como se comporta:** Possui dois construtores: um para ações do discente (`"Discente: " + nomeDiscente`) e outro para comissão/coordenação (`nomeCompleto + " (" + perfil.name() + ")"`). É salvo automaticamente em cascata quando adicionado à lista `solicitacao.getHistoricos()`.

---

## 3. Camada DAO (`br.ufrrj.si.web2.dao`)

### `DAOInterface.java`
- **O que faz:** Interface genérica com as operações JPA básicas: `persist`, `remove`, `merge`, `refresh`.

### `DAO.java`
- **O que faz:** Implementação base genérica (`DAO<T>`) usada por todos os DAOs especializados.
- **Como se comporta:**
  - Mantém `private static EntityManagerFactory factory` (criada uma única vez para `"sgha"`) e `protected EntityManager manager` por instância de DAO (cada servlet cria seu DAO na requisição e fecha no `finally` — evitando conflito entre threads no Tomcat).
  - Usa **Reflection** (`ParameterizedType`) nos métodos `find(chave)`, `findAll()` e `findByField(campo, valor)` para descobrir em tempo de execução qual é a classe da subclasse (ex.: `Solicitacao` em `SolicitacaoDAO`).
  - `remove(obj)`: garante que o objeto está gerenciado (`em.contains(obj)` ou `em.merge(obj)`) antes de chamar `em.remove(obj)`.
  - Controle transacional explícito: `begin()`, `commit()` (que também chama `getManager().clear()` para limpar o cache de 1º nível), `flush()` e `rollback()`.

### `DiscenteDAO.java` (`extends DAO<Discente>`)
- **O que faz:** Consultas e cadastro automático de alunos.
- **Métodos:**
  - `buscarPorMatricula(matricula)`: usa `findByField("matricula", ...)`.
  - `buscarOuCriarDiscente(nome, matricula)`: se a matrícula já existe, **retorna o existente sem alterar**; senão abre transação, persiste novo `Discente`, commita e retorna.

### `MembroComissaoDAO.java` (`extends DAO<MembroComissao>`)
- **O que faz:** Busca usuários da comissão e popula dados iniciais.
- **Métodos:**
  - `buscarPorUsername(username)`: consulta JPQL por `username`.
  - `popularMembrosSeVazio()`: se `findAll()` estiver vazio, cria os 6 membros (`cmendes`, `apatricia`, `rmarques`, `tfranca`, `msecretaria`, `hsouza`) com suas `AtuacaoComissao` e persiste em cascata.

### `SolicitacaoDAO.java` (`extends DAO<Solicitacao>`)
- **O que faz:** Consultas específicas de solicitações, filtragem por perfil e detecção de duplicidade.
- **Métodos:**
  - `listarPorDiscente(discenteId)`: JPQL `select s from Solicitacao s where s.discente.id = :id order by s.id`.
  - `listarPorPerfil(atuacao, buscaDiscente)`: busca todas e aplica os filtros de visibilidade:
    1. Nunca mostra `CRIADA` (rascunho exclusivo do discente).
    2. Só mostra `CANCELADA` para `COORDENADOR` e `SECRETARIO`.
    3. Verifica `atuacao.podeVerTipoHoras(s.getTipoHoras())`.
    4. Se `buscaDiscente` não for vazio, filtra por trecho no nome ou na matrícula (case-insensitive).
  - `buscarDuplicadas(atual)`: chama `listarPorDiscente(atual.getDiscente().getId())` (ou seja, busca em **todas as comissões**), ignora a própria solicitação e rascunhos `CRIADA`, e considera duplicada se o `nomeDocumento` em minúsculas for igual ou um contiver o outro (`equals` ou `contains`).

### `AtuacaoComissaoDAO.java` e `HistoricoStatusDAO.java`
- **O que fazem:** Subclasses concretas de `DAO<T>` prontas para consultas futuras específicas dessas entidades (hoje são persistidas em cascata por `MembroComissao` e `Solicitacao`).

---

## 4. Camada Controller / Servlets (`br.ufrrj.si.web2.controller`)

### `AcessoDiscenteServlet.java` (`@WebServlet("/acessoDiscente")`)
- **O que faz:** Ponto de entrada do discente e recarregamento do painel dele.
- **Como se comporta:**
  - `doPost`: lê `nomeCompleto` e `matricula`. Se vazios, coloca `erroLogin` no request e faz `forward` para `/index.jsp`. Senão chama `DiscenteDAO.buscarOuCriarDiscente()`, carrega suas solicitações (`SolicitacaoDAO.listarPorDiscente`), salva `discenteLogado` na `HttpSession` e faz `forward` para `/discente.jsp`.
  - `doGet`: verifica se existe `discenteLogado` na sessão (`request.getSession(false)`). Se não houver (sessão expirada ou sem login), redireciona para `index.jsp`; se houver, atualiza a lista de solicitações e abre `/discente.jsp`.

### `SolicitacaoServlet.java` (`@WebServlet("/solicitacao")`, `@MultipartConfig`)
- **O que faz:** Trata criação (com upload de comprovante) e todas as ações do discente sobre suas solicitações.
- **Configuração de upload:** `fileSizeThreshold = 1 MB`, `maxFileSize = 5 MB`, `maxRequestSize = 10 MB`.
- **Como se comporta (`doPost`):**
  - Exige `discenteLogado` na sessão; caso contrário redireciona para `index.jsp`.
  - Verifica o parâmetro `acao`:
    - `salvar_rascunho` ou `enviar_comissao`: lê campos do formulário, obtém o arquivo via `request.getPart("arquivoComprovante")`, tenta gravar em `/uploads/sgha` (ou faz fallback para `~/uploads/sgha` se não tiver permissão em `/`) com nome único (`matricula_timestamp_nomeOriginal`), cria `Solicitacao`, chama `atualizarStatusPorDiscente(CRIADA)` (e depois `ENVIADA` se `enviar_comissao`), persiste com `merge` + `commit`.
    - Para ações em solicitação existente (`excluir`, `enviar`, `cancelar`, `aceitar`, `recurso`, `recurso_colegiado`): busca a solicitação pelo `idSolicitacao`, confirma que pertence ao `discenteLogado` (segurança de posse!), executa a transição via `s.atualizarStatusPorDiscente(...)` (ou `solicitacaoDAO.remove(s)` apenas se `status == CRIADA`) e salva no banco.
  - Em caso de erro de regra de negócio (`Exception`), faz `rollback()` e envia `erro` para `/discente.jsp`.
  - Atualiza `discenteLogado.setSolicitacoes(...)` na sessão e faz `forward` para `/discente.jsp`.
  - `doGet`: redireciona para `acessoDiscente`.

### `LoginComissaoServlet.java` (`@WebServlet("/loginComissao")`)
- **O que faz:** Autentica membros da comissão/coordenação/secretaria e carrega o painel de avaliação.
- **Como se comporta:**
  - `doPost`: garante dados iniciais (`popularMembrosSeVazio()`), busca `MembroComissao` por `username` e confere `senha`. Em seguida chama `membro.getAtuacaoVigente()`: se for `null` (mandato expirado ou inativo), bloqueia e volta para `index.jsp` com `erroLogin`. Se válido, guarda `membroLogado` e `atuacaoVigente` na sessão e chama `carregarTelaComissao`.
  - `doGet`: usado ao clicar em **Abrir** (`?id=...`) ou ao **Buscar** (`?buscaDiscente=...`). Verifica se há `atuacaoVigente` na sessão e chama `carregarTelaComissao`.
  - `carregarTelaComissao`: busca a lista filtrada (`listarPorPerfil(atuacao, buscaDiscente)`), seleciona a solicitação pelo parâmetro `id` **somente se ela existir dentro da lista permitida** (impede acesso direto por URL a rascunhos `CRIADA` ou itens de outra comissão!), busca possíveis `duplicadas` e encaminha (`forward`) para `/comissao.jsp`.

### `AvaliarServlet.java` (`@WebServlet("/avaliar")`)
- **O que faz:** Processa pareceres, rejeições, restaurações e cancelamentos administrativos.
- **Como se comporta (`doPost`):**
  - Confere sessão (`atuacaoVigente`).
  - Busca a `Solicitacao` por `idSolicitacao`, abre transação e trata `decisao`:
    - `RESTAURAR`: recupera `statusAnteriorAoCancelamento` (ou `ENVIADA` se nulo) e chama `atualizarStatusPorComissao(...)` — que só permite se for `COORDENADOR`.
    - `CANCELAR_ADMIN`: envia para `CANCELADA` (só `COORDENADOR` em `CONCLUIDO`).
    - `APROVAR` ou `REJEITAR`: atualiza `nomeDocumento` (ajuste permitido à comissão), `observacaoParecerPublico`, `observacaoAdministrativa` e `horasConcedidas` (`0` se `REJEITAR`). Define `novoStatus`: `AVALIADA` (normal), `AVALIADA_APOS_RECURSO` (se estava em `RECURSO`) ou `CONCLUIDO` (se estava em `RECURSO_COLEGIADO`). Chama `s.atualizarStatusPorComissao(...)`, faz `merge` e `commit`.
  - Em caso de exceção, faz `rollback()` e coloca `e.getMessage()` em `erro`.
  - Recarrega a fila, a solicitação selecionada e `duplicadas`, e faz `forward` para `/comissao.jsp`.

### `LogoutServlet.java` (`@WebServlet("/logout")`)
- **O que faz:** Encerra a sessão de qualquer usuário (discente ou comissão).
- **Como se comporta:** No `doGet`, pega a sessão existente (`getSession(false)`), chama `session.invalidate()` e redireciona (`sendRedirect`) para `index.jsp`.

---

## 5. Camada View (`src/main/webapp`) e Utilitário

### `index.jsp`
- **O que faz:** Portal inicial com dois formulários lado a lado: Área do Discente (`POST` → `acessoDiscente`) e Área da Comissão (`POST` → `loginComissao`), além do quadro de contas pré-cadastradas e alerta `<c:if test="${not empty erroLogin}">`.

### `discente.jsp`
- **O que faz:** Painel do aluno logado (`${discenteLogado}`).
- **Como se comporta:**
  - Barra superior com nome, matrícula e link para `logout`.
  - Card de resumo de horas concluídas lendo `${discenteLogado.horasExtensao}`, `horasComplementar`, `horasEstagio`.
  - Formulário `enctype="multipart/form-data"` enviando para `solicitacao` com dois botões de submit (`acao="salvar_rascunho"` e `acao="enviar_comissao"`).
  - Tabela `<c:forEach var="s" items="${discenteLogado.solicitacoes}">` exibindo somente `observacaoParecerPublico` (nunca `observacaoAdministrativa`) e renderizando os botões corretos conforme `s.status` via `<c:if>`.

### `comissao.jsp`
- **O que faz:** Painel de avaliação / consulta da comissão, coordenação ou secretaria.
- **Como se comporta:**
  - Barra superior com `${atuacaoVigente.perfil}` / `${membroLogado.nomeCompleto}` e link para `logout`.
  - Formulário `GET` para `loginComissao` filtrando por `buscaDiscente`.
  - Tabela `listaSolicitacoes` com link `loginComissao?id=${item.id}` para selecionar um processo.
  - Card da `solicitacaoSelecionada`:
    - Bloco amarelo `<c:if test="${not empty duplicadas}">` listando possíveis duplicidades cruzadas e seus pareceres anteriores.
    - Variável JSTL `<c:set var="podeAvaliar" ...>` que libera edição apenas quando não é `SECRETARIO` e o status permite parecer pelo perfil atual (`RECURSO_COLEGIADO` só libera para `COORDENADOR`).
    - Formulário `POST` para `avaliar` com campos `readonly` quando `not podeAvaliar`, e `<c:choose>` decidindo quais botões mostrar (`RESTAURAR`, `CANCELAR_ADMIN`, `REJEITAR`/`APROVAR` ou mensagem informativa).
    - Tabela final listando `solicitacaoSelecionada.historicos` (trilha de auditoria).

### `TesteDominioSGHA.java` (`br.ufrrj.si.web2.util`)
- **O que faz:** Classe com método `main` executável via `./gradlew rodarTeste` ou pelo Eclipse.
- **Como se comporta:**
  1. Testa o modelo em memória criando `MembroComissao`, `AtuacaoComissao`, `Discente` e `Solicitacao`, simulando as transições `CRIADA` → `ENVIADA` → `AVALIADA` → `ACEITA` (que vira `CONCLUIDO`) e imprimindo o histórico.
  2. Testa a camada DAO + MySQL chamando `popularMembrosSeVazio()`, `buscarOuCriarDiscente()` e `listarPorDiscente()`.

