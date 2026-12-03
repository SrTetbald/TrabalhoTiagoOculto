# Plano de Apresentação ao Vivo — SGHA

Este guia organiza a demonstração do **SGHA (Sistema de Gestão de Horas Acadêmicas)** para a apresentação e arguição oral. Como o professor acompanha o sistema **rodando na tela**, abre arquivos específicos e faz perguntas para **todos os integrantes**, o roteiro abaixo conecta cada clique na interface ao arquivo exato que está sendo executado.

---

## 1. Preparação Antes de Começar (Checklist)

Antes de chamar o professor ou compartilhar a tela, deixe tudo conferido:

1. **Banco MySQL ativo** na porta `3306` (banco `sgha`, usuário `root`, senha vazia — conforme `persistence.xml`):
   - **No seu PC** (onde só o MySQL está em container):
     ```bash
     docker start mysql-sgha
     ```
   - **No PC do professor (sem Docker, MySQL/XAMPP local + Tomcat):** o `SGHA.war` **não depende do Docker**. Para a aplicação, basta existir qualquer MySQL/MariaDB respondendo em `localhost:3306`. Pontos para conferir antes de subir o `.war` no Tomcat dele:
     1. **Versão do Tomcat e do Java:** precisa ser **Tomcat 10.1+** (pacote `jakarta.servlet.*`) e **Java 17+**. Não funciona no Tomcat 9 (`javax.servlet.*`).
     2. **Usuário e senha do MySQL em `persistence.xml`:** está configurado para `root` com senha vazia (`""`). Se o MySQL do professor tiver senha (ou outra porta), ajuste `raiz/src/main/resources/META-INF/persistence.xml` e gere o `.war` novamente (`./gradlew clean war`), ou ajuste `WEB-INF/classes/META-INF/persistence.xml` após o Tomcat descompactar o `.war`.
     3. **Criação do banco e tabelas:** `createDatabaseIfNotExist=true` cria o banco `sgha` sozinho, `hbm2ddl.auto = update` cria as 5 tabelas sozinho, e `MembroComissaoDAO.popularMembrosSeVazio()` cria os 6 usuários da comissão no primeiro login da comissão. (Mas o serviço MySQL precisa estar ligado!)
     4. **Pasta de uploads:** em Linux sem permissão em `/`, `SolicitacaoServlet` grava em `~/uploads/sgha`; no Windows, `/uploads/sgha` grava em `C:\uploads\sgha` (ou `D:\uploads\sgha`, conforme o disco onde o Tomcat roda).
2. **Apache Tomcat 10.1 standalone rodando** fora do Eclipse com `SGHA.war` publicado em `webapps/`:
   ```bash
   ~/apache-tomcat-10.1.62/bin/startup.sh
   ```
3. **Navegador aberto** em `http://localhost:8080/SGHA/`.
4. **IDE / Editor aberto** com o projeto `raiz/` pronto para mostrar rapidamente os pacotes `model`, `dao`, `controller`, `webapp` e os arquivos `build.gradle`, `persistence.xml` e `web.xml`.
5. **Arquivo de teste para upload** separado (ex.: um PDF ou imagem PNG/JPG pequena de menos de 5 MB) e pasta de uploads acessível (`~/uploads/sgha/` ou `/uploads/sgha/`).
6. **Contas de teste à mão** (também exibidas no rodapé do `index.jsp`):
   - **Discente com histórico:** `Carlos Eduardo da Silva` | Matrícula `2023019823` (ou qualquer matrícula nova para provar o cadastro automático).
   - **Extensão:** `cmendes` / `123456`
   - **Complementares:** `apatricia` / `123456`
   - **Estágio:** `rmarques` / `123456`
   - **Coordenador:** `tfranca` / `admin123`
   - **Secretário:** `msecretaria` / `123456`
   - **Mandato Expirado (bloqueio):** `hsouza` / `123456`

---

## 2. Roteiro da Demonstração ao Vivo (Passo a Passo)

### Bloco A — Visão Geral da Arquitetura e Build (~2 min)
**O que mostrar na tela/código:**
- `raiz/build.gradle`: mostrar que o projeto usa Gradle (`java`, `war`, `eclipse-wtp`), gera `SGHA.war` e gerencia Jakarta Servlet 6.0 (`providedCompile`), JSTL 3.0, Hibernate 6.6.4 e MySQL Connector/J 8.3.0.
- `raiz/src/main/resources/META-INF/persistence.xml`: mostrar a unidade de persistência `"sgha"`, conexão JDBC com o MySQL e `hibernate.hbm2ddl.auto = update`.
- `raiz/src/main/webapp/WEB-INF/web.xml`: mostrar a página inicial `index.jsp` e o `<session-timeout>2</session-timeout>` (2 minutos).

**Frase-chave:** *"Seguimos o padrão MVC: as JSPs cuidam só da exibição com EL e JSTL, os Servlets recebem as requisições HTTP e controlam sessão/fluxo, o Model concentra as entidades JPA e regras de negócio, e os DAOs isolam o acesso ao MySQL via Hibernate."*

---

### Bloco B — Módulo do Discente e Upload (~4 min)
1. **Portal (`index.jsp`) → Login do Discente (`AcessoDiscenteServlet`):**
   - Informar um **nome e matrícula novos** (ex.: `Maria Clara` / `2024001122`) e clicar em **Acessar**.
   - **Explicar:** `AcessoDiscenteServlet.doPost()` chama `DiscenteDAO.buscarOuCriarDiscente()`. Como a matrícula não existe no MySQL, ele cria e persiste o `Discente` automaticamente e o coloca na sessão (`discenteLogado`).
   - Fazer logout (`LogoutServlet` → `session.invalidate()`) e entrar com `Carlos Eduardo da Silva` (`2023019823`) para mostrar que quando a matrícula já existe, o sistema não cria outro registro nem altera o cadastrado — apenas lista as solicitações existentes.

2. **Nova Solicitação e Upload (`SolicitacaoServlet`):**
   - Em `discente.jsp`, preencher:
     - Tipo: **Comissão de Ações Extensionistas** (`EXTENSAO`)
     - Nome do Documento: `Certificado Semana Academica SI`
     - Anexar um PDF/JPG e informar horas (ex.: `20`) e observação.
   - Primeiro clicar em **Salvar Rascunho (Criada)**.
   - **Explicar:** `SolicitacaoServlet` usa `@MultipartConfig` (máx. 5 MB por arquivo), salva o arquivo físico **fora do Tomcat** (`/uploads/sgha` ou `~/uploads/sgha`) com nome único (`matricula_timestamp_nome`) e grava no banco apenas o caminho em `caminhoArquivoComprovante`.
   - Mostrar os botões disponíveis em `CRIADA`: **Enviar**, **Cancelar** e **Excluir**.
   - Criar um segundo rascunho rápido e clicar em **Excluir** para provar que `CRIADA` permite exclusão física (`solicitacaoDAO.remove(s)`).
   - Na primeira solicitação, clicar em **Enviar** (`CRIADA` → `ENVIADA`). Mostrar que os botões **Enviar** e **Excluir** somem: agora só resta **Cancelar**.

3. **Simulando Duplicidade Cruzada (preparação para o Bloco C):**
   - Cadastrar e enviar diretamente (**Salvar e Enviar**) uma segunda solicitação para **Comissão de Atividades Complementares** (`COMPLEMENTAR`) com nome parecido, ex.: `Semana Academica SI 2026`.

4. Clicar em **Sair (Logout)** (`/logout`).

---

### Bloco C — Módulo da Comissão, Vigência, RBAC e Duplicidade (~4 min)
1. **Bloqueio de Mandato Expirado (`LoginComissaoServlet`):**
   - Tentar entrar com `hsouza` / `123456`.
   - **Explicar:** o usuário e a senha existem no banco (`MembroComissao`), mas `membro.getAtuacaoVigente()` retorna `null` porque a `dataValidade` da `AtuacaoComissao` já venceu (`isVigenteHoje()` é `false`). O sistema barra o acesso.

2. **Acesso da Comissão Específica + Alerta de Duplicidade (`cmendes` / `123456`):**
   - Entrar como `cmendes` (Comissão de Extensão).
   - **Mostrar na tela:**
     - Só aparecem solicitações de `EXTENSAO` (não aparecem as de `COMPLEMENTAR` ou `ESTAGIO`, nem rascunhos `CRIADA`, nem `CANCELADA`).
     - Abrir a solicitação `Certificado Semana Academica SI`: aparece o **Alerta de Possível Duplicidade Cruzada** amarelo mostrando a outra solicitação em `COMPLEMENTAR` (`Semana Academica SI 2026`), mesmo sendo de outra comissão!
     - Ajustar o nome do documento (se quiser demonstrar a edição pela comissão), informar horas concedidas (ex.: `15`), preencher **Parecer da Comissão (Público)** e **Observação Administrativa (Privada)**, e clicar em **Emitir Parecer** (`AvaliarServlet`).
   - **Mostrar na tabela embaixo (`comissao.jsp`):** a **Trilha de Auditoria (`HistoricoStatus`)** registrou data/hora, status `AVALIADA` e o responsável com função: `Prof. Carlos Mendes (COMISSAO_EXTENSAO)`.

3. **Visibilidade da Observação Privada vs. Pública:**
   - Fazer logout e entrar rapidamente como o discente (`2023019823`).
   - Mostrar que em `discente.jsp` aparece o **Parecer Público**, mas a **Observação Administrativa** não é exibida em lugar nenhum para o aluno.

---

### Bloco D — Recursos, Coordenador e Secretário (~4 min)
1. **Fluxo de Recurso (ainda na tela do Discente):**
   - Na solicitação `AVALIADA`, clicar em **Recurso** (`AVALIADA` → `RECURSO`).
   - Sair, entrar como `cmendes`, avaliar novamente (`RECURSO` → `AVALIADA_APOS_RECURSO`).
   - Sair, entrar como discente e clicar em **Recurso Colegiado** (`AVALIADA_APOS_RECURSO` → `RECURSO_COLEGIADO`).
   - Entrar como `cmendes` e abrir a solicitação: mostrar que a comissão comum **não consegue mais avaliar** (`Recurso ao Colegiado aguarda decisão final do Coordenador`).

2. **Prerrogativas do Coordenador (`tfranca` / `admin123`):**
   - Entrar como `tfranca`.
   - Mostrar que o Coordenador vê **todas as comissões** e também solicitações `CANCELADA`.
   - Avaliar a solicitação em `RECURSO_COLEGIADO`: ao emitir parecer, ela avança automaticamente para **`CONCLUIDO`** e grava no histórico `Prof. Tiago França (COORDENADOR)`.
   - Demonstrar também o botão **Restaurar Solicitação Cancelada** em alguma solicitação cancelada (volta ao `statusAnteriorAoCancelamento`).
   - Voltar rapidamente no discente para mostrar o painel superior de **Horas Concluídas** atualizado (`discente.getHorasExtensao()` só soma solicitações com status `CONCLUIDO`).

3. **Acesso do Secretário (`msecretaria` / `123456`):**
   - Entrar como `msecretaria`.
   - Testar o campo **Buscar discente por nome ou matrícula** (`buscaDiscente` no `LoginComissaoServlet` / `SolicitacaoDAO.listarPorPerfil`).
   - Mostrar que o Secretário vê todas as solicitações, pareceres públicos, observações administrativas e histórico, mas os campos ficam `readonly` e não há botões de decisão (`Perfil Secretário possui acesso somente de consulta`).

---

## 3. Como Dividir as Explicações no Grupo (e o que TODOS precisam saber)

Mesmo dividindo quem guia cada parte da demonstração, **o professor pergunta para qualquer membro sobre qualquer trecho de código**. Sugestão de divisão para conduzir a fala, com preparação cruzada:

| Integrante | Conduz na demo | Arquivos principais que apresenta | O que os outros também precisam saber responder |
|---|---|---|---|
| **Membro 1** | Visão geral, Gradle, ORM e Banco | `build.gradle`, `persistence.xml`, `web.xml`, `DAO.java`, `TesteDominioSGHA.java` | Como o `DAO` usa `EntityManagerFactory` e `EntityManager`; diferença de `persist` vs `merge`; para que serve `providedCompile`. |
| **Membro 2** | Camada Model e Máquina de Estados | `StatusSolicitacao.java`, `TipoHoras.java`, `Discente.java`, `Solicitacao.java`, `HistoricoStatus.java`, `MembroComissao.java`, `AtuacaoComissao.java` | Onde fica a validação de transição de status; como funciona `AtuacaoComissao.isVigenteHoje()`; por que `HistoricoStatus` guarda a atuação. |
| **Membro 3** | Fluxo do Discente e Upload | `index.jsp`, `discente.jsp`, `AcessoDiscenteServlet.java`, `SolicitacaoServlet.java`, `DiscenteDAO.java`, `LogoutServlet.java` | Como funciona `@MultipartConfig`; onde o arquivo é salvo e o que vai para o banco; por que só exclui em `CRIADA`. |
| **Membro 4** | Fluxo da Comissão, RBAC e Duplicidade | `comissao.jsp`, `LoginComissaoServlet.java`, `AvaliarServlet.java`, `SolicitacaoDAO.java`, `MembroComissaoDAO.java` | Como o sistema filtra por perfil; como funciona a duplicidade cruzada; diferença entre parecer público e administrativo; uso de JSTL/EL sem `<% %>`. |

---

## 4. Dicas Rápidas para Responder Bem na Arguição

1. **Sempre diga em qual camada está o código:** *"Essa regra não fica na JSP nem no Servlet — ela está no Model (`Solicitacao` / `StatusSolicitacao`)"*. O professor valoriza muito a separação MVC.
2. **Aponte o nome exato da classe e do método:** Em vez de *"o sistema verifica"*, diga *"o método `podeMudarPara()` do enum `StatusSolicitacao` verifica..."*.
3. **Se não lembrar de uma linha na hora:** Peça para olhar a classe no editor e leia o fluxo de cima para baixo (`request.getParameter` → chamada do `DAO` / `Model` → `request.setAttribute` → `RequestDispatcher.forward`).
4. **Saiba explicar as simplificações conscientes do projeto:** Por exemplo, por que a senha está em texto puro (permitido no enunciado), por que as listas usam `FetchType.EAGER` (evita erro de sessão fechada do Hibernate ao renderizar na JSP) e como o fallback de `/uploads/sgha` para `~/uploads/sgha` evita erro de permissão no Linux.

