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
   - Script `src/main/resources/dados_iniciais.sql` e método `MembroComissaoDAO.popularDadosIniciaisSeVazio()` para cadastrar automaticamente os 6 membros da comissão e solicitações iniciais caso o banco esteja vazio.
5. **Servlets, Upload e Transições Iniciais Persistidas via ORM**:
   - `AcessoDiscenteServlet`, `SolicitacaoServlet` (`@MultipartConfig`), `LoginComissaoServlet`, `AvaliarServlet` e `LogoutServlet` operando 100% via JPA/Hibernate no MySQL.
   - Operações de listagem filtrada por perfil, criação com upload, envio, cancelamento, exclusão (apenas em `CRIADA`), avaliação, aceite, abertura de recurso e restauração pelo Coordenador funcionando e gravando trilha de auditoria (`HistoricoStatus`) no banco.
