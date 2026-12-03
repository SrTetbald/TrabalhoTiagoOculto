# Estado Atual do Projeto — SGHA

## Entregável 2 (Concluído)
- Modelagem inicial das entidades e enums, `TesteDominioSGHA`, servlets iniciais, JSPs e upload com `@MultipartConfig` fora do container.

## Entregável 3 (Concluído)
1. **Estrutura Gradle (`build.gradle`)**:
   - Projeto migrado para Gradle (`plugins: java, war, eclipse-wtp`), gerenciando automaticamente as dependências de Jakarta Servlet 6.0, JSTL 3.0, Hibernate ORM 6.6 e MySQL Connector/J 8.3.
   - Geração do pacote `build/libs/SGHA.war` e wrapper `./gradlew`.
2. **Mapeamento JPA dos POJOs**:
   - Entidades `Discente`, `Solicitacao`, `HistoricoStatus`, `MembroComissao` e `AtuacaoComissao` mapeadas com `jakarta.persistence.*` (`@Entity`, `@Table`, `@Id`, `@GeneratedValue`, `@ManyToOne`, `@OneToMany`, `@Enumerated`).
3. **Integração do DAO e Classes Especializadas**:
   - `DAO<T>` (implementando `DAOInterface<T>`) integrado à unidade de persistência `"sgha"`.
   - Classes DAO especializadas implementadas em `br.ufrrj.si.web2.dao`: `DiscenteDAO`, `MembroComissaoDAO`, `SolicitacaoDAO`, `AtuacaoComissaoDAO` e `HistoricoStatusDAO`.
   - `BancoMemoria` removido.
4. **Configuração do ORM e Banco de Dados MySQL (`persistence.xml`)**:
   - `src/main/resources/META-INF/persistence.xml` configurado para o MySQL (`localhost:3306/sgha`, usuário `root`, senha vazia) com `hibernate.hbm2ddl.auto = update`.
   - Script `src/main/resources/dados_iniciais.sql` e método `MembroComissaoDAO.popularMembrosSeVazio()` para cadastrar automaticamente os 6 membros da comissão e solicitações iniciais caso o banco esteja vazio.
5. **Servlets, Upload e Transições Iniciais Persistidas via ORM**:
   - `AcessoDiscenteServlet`, `SolicitacaoServlet` (`@MultipartConfig`), `LoginComissaoServlet`, `AvaliarServlet` e `LogoutServlet` operando 100% via JPA/Hibernate no MySQL.
   - Operações de listagem filtrada por perfil, criação com upload, envio, cancelamento, exclusão (apenas em `CRIADA`), avaliação, aceite, abertura de recurso e restauração pelo Coordenador funcionando e gravando trilha de auditoria (`HistoricoStatus`) no banco.

## Revisão Final para Entrega do Trabalho (Concluída)
- Regras de `RECURSO_COLEGIADO` e cancelamento administrativo de `CONCLUIDO` restritas ao `COORDENADOR` em `Solicitacao`, `AvaliarServlet` e `comissao.jsp`.
- Proteção contra abertura direta por URL (`?id=`) de rascunhos (`CRIADA`) ou canceladas por comissões comuns em `LoginComissaoServlet`.
- Filtro de busca por nome/matrícula do discente adicionado em `SolicitacaoDAO`, `LoginComissaoServlet` e `comissao.jsp` (atendendo à consulta do Secretário e das comissões).
- `build.gradle` ajustado para não empacotar `jakarta.el-api` (já fornecido pelo Tomcat 10.1) nem `protobuf-java`, com task `rodarTeste` restaurada.
- `raiz/build/libs/SGHA.war` gerado via Gradle e validado em deploy *standalone* no Tomcat 10.1.62 fora do Eclipse.

## Preparação para Apresentação / Arguição
- Material completo criado em `./apresentação/`:
  - `00-resumo-geral-java-web.md`: explicação direta ("papo reto") de Servlet, JSP, EL/JSTL, Sessão, Upload, JPA/Hibernate, DAO e Gradle usando o código do projeto.
  - `01-plano-apresentacao.md`: checklist, roteiro passo a passo da demonstração ao vivo e divisão do grupo.
  - `02-mapa-de-arquivos-e-componentes.md`: explicação de cada arquivo e componente em `raiz/`.
  - `03-regras-de-negocio-no-codigo.md`: rastreamento direto da tela para classe/método/JSP.
  - `04-perguntas-e-respostas-arguicao.md`: perguntas prováveis do professor com respostas técnicas objetivas.
  - `05-explicacao-codigo-mvc-e-dependencias.md`: explicação do MVC na prática, dependências arquivo por arquivo e trechos principais do código.
