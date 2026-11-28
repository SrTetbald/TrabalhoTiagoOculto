# Arquitetura do Sistema — SGHA (Entregável 3)

## Gerenciamento de Build e Dependências (Gradle)

- `raiz/build.gradle` e `raiz/settings.gradle`: configuram o projeto Java Web (`war` e `eclipse-wtp`) e baixam automaticamente:
  - `jakarta.servlet:jakarta.servlet-api:6.0.0` (`providedCompile`)
  - `jakarta.servlet.jsp.jstl:jakarta.servlet.jsp.jstl-api:3.0.0` e `org.glassfish.web:jakarta.servlet.jsp.jstl:3.0.1`
  - `org.hibernate.orm:hibernate-core:6.6.4.Final`
  - `com.mysql:mysql-connector-j:8.3.0`
- `raiz/src/main/resources/META-INF/persistence.xml`: configura a unidade de persistência `"sgha"` usando Hibernate e MySQL (`jdbc:mysql://localhost:3306/sgha`, `hbm2ddl.auto = update`).

## Pacotes (`br.ufrrj.si.web2`)

- `br.ufrrj.si.web2.model`: entidades JPA (`Discente`, `Solicitacao`, `HistoricoStatus`, `MembroComissao`, `AtuacaoComissao`) e enums (`StatusSolicitacao`, `TipoHoras`).
- `br.ufrrj.si.web2.dao`:
  - `DAOInterface<T>` e `DAO<T>`: DAO genérico do professor usando `EntityManager` (`jakarta.persistence`).
  - `DiscenteDAO`: busca por matrícula e cadastro automático no primeiro acesso.
  - `MembroComissaoDAO`: busca por username e carga inicial automática das contas da comissão (`popularDadosIniciaisSeVazio`).
  - `SolicitacaoDAO`: listagem por discente, listagem filtrada pelo perfil da comissão (`listarVisiveisPorAtuacao`) e verificação de duplicidade cruzada (`buscarDuplicadas`).
  - `AtuacaoComissaoDAO` e `HistoricoStatusDAO`: DAOs especializados das respectivas entidades.
- `br.ufrrj.si.web2.controller`:
  - `AcessoDiscenteServlet` (`/acessoDiscente`): identifica/cadastra discente no MySQL e lista suas solicitações.
  - `SolicitacaoServlet` (`/solicitacao` com `@MultipartConfig`): salva comprovante fora do container (`/uploads/sgha` ou `~/uploads/sgha`), persiste nova solicitação e executa transições do discente (enviar, cancelar, excluir em `CRIADA`, aceitar, abrir recurso).
  - `LoginComissaoServlet` (`/loginComissao`): autentica membro no MySQL, checa vigência do mandato (`getAtuacaoVigente()`) e carrega fila filtrada + alerta de duplicidade.
  - `AvaliarServlet` (`/avaliar`): registra parecer da comissão/coordenador (ou restauração de cancelada pelo coordenador) no MySQL.
  - `LogoutServlet` (`/logout`): encerra a sessão (`session.invalidate()`).
- `br.ufrrj.si.web2.util`:
  - `TesteDominioSGHA`: classe com `main` que valida o domínio, a máquina de estados e a persistência no MySQL via DAO.

## Páginas JSP (`src/main/webapp`)

- `index.jsp`: portal inicial de acesso (Discente e Comissão).
- `discente.jsp`: resumo de horas concluídas, formulário de nova solicitação com upload e tabela de solicitações com botões de transição de status.
- `comissao.jsp`: fila de solicitações filtrada pelo perfil, alerta de duplicidade cruzada, formulário de parecer e tabela da trilha de auditoria (`HistoricoStatus`).
