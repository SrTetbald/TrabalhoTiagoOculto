# Roteiro de Apresentação e Arguição — Entregável 3 (SGHA)

Roteiro direto cobrindo todos os pontos pedidos no **Entregável 3** + respostas rápidas para perguntas comuns na arguição oral.

---

## 1. Estrutura Gradle (`build.gradle` e `settings.gradle`)
- Mostrar `raiz/build.gradle`:
  - Plugins `java`, `war` (gera o `SGHA.war`) e `eclipse-wtp` (integração com Eclipse/Tomcat).
  - Dependências baixadas automaticamente do Maven Central:
    - `jakarta.servlet-api` com `providedCompile` *(porque o Tomcat 10 já fornece essa lib em execução, então não precisa ir dentro do `.war`)*.
    - `jakarta.servlet.jsp.jstl` *(para usar `<c:forEach>`, `<c:if>` nas JSPs sem código Java `<% %>`)*.
    - `hibernate-core` *(implementação do JPA/ORM)*.
    - `mysql-connector-j` *(driver JDBC para conectar no MySQL)*.

## 2. Mapeamento JPA dos POJOs (`br.ufrrj.si.web2.model`)
- Abrir `Discente.java`, `Solicitacao.java`, `HistoricoStatus.java`, `MembroComissao.java` e `AtuacaoComissao.java`:
  - `@Entity` e `@Table(name = "...")` ligam cada classe à sua tabela no MySQL.
  - `@Id` + `@GeneratedValue(strategy = GenerationType.IDENTITY)` usa o `AUTO_INCREMENT` do MySQL.
  - `@ManyToOne` / `@OneToMany(mappedBy = ..., cascade = CascadeType.ALL)` mapeiam as chaves estrangeiras (`discente_id`, `solicitacao_id`, `membro_id`, `atuacao_comissao_id`).
  - `@Enumerated(EnumType.STRING)` grava o nome do enum (`EXTENSAO`, `ENVIADA`, `COORDENADOR`) em vez de número `0, 1, 2`.

## 3. Configuração do ORM e Banco de Dados (`persistence.xml`)
- Abrir `src/main/resources/META-INF/persistence.xml`:
  - Unidade de persistência `name="sgha"` com `HibernatePersistenceProvider`.
  - Conexão JDBC no MySQL (`localhost:3306/sgha`, usuário `root`).
  - `hibernate.hbm2ddl.auto = update` → o Hibernate gera/atualiza automaticamente as 5 tabelas (`discentes`, `solicitacoes`, `historico_status`, `membros_comissao`, `atuacoes_comissao`) sem precisarmos criar tabela na mão.
- *(Opcional)* Mostrar as tabelas criadas no MySQL via terminal:
  ```bash
  docker exec mysql-sgha mysql -uroot sgha -e "SHOW TABLES;"
  ```

## 4. Camada DAO (`br.ufrrj.si.web2.dao`)
- Mostrar `DAOInterface<T>` e `DAO<T>` (baseados no modelo do professor):
  - `EntityManagerFactory` é criado uma vez para `"sgha"`.
  - Cada DAO abre seu próprio `EntityManager` (`open()` / `close()`) e controla transações com `begin()`, `commit()` e `rollback()`.
  - Métodos genéricos: `persist`, `merge`, `remove`, `find`, `findAll`, `findByField` (JPQL).
- Mostrar os **DAOs especializados**:
  - `DiscenteDAO`: `buscarPorMatricula` e `buscarOuCriarDiscente` (cadastro automático no 1º acesso).
  - `MembroComissaoDAO`: `buscarPorUsername` e `popularMembrosSeVazio` (popula as 6 contas pré-cadastradas).
  - `SolicitacaoDAO`: `listarPorDiscente`, `listarPorPerfil` (filtra por comissão e esconde `CRIADA`/`CANCELADA`) e `buscarDuplicadas` (alerta cruzado).
  - `AtuacaoComissaoDAO` e `HistoricoStatusDAO`.

## 5. Demonstração ao Vivo no Tomcat (`http://localhost:8080/SGHA/`)
1. **Módulo do Discente:**
   - Acessar informando nome + matrícula (mostrar cadastro automático se for matrícula nova, ou listagem se já existir).
   - Cadastrar nova solicitação anexando um PDF/imagem (`SolicitacaoServlet` com `@MultipartConfig`) → mostrar que o arquivo foi salvo fora do Tomcat (`/home/srtetbald/uploads/sgha/`) e só o caminho foi gravado no banco em `caminhoArquivoComprovante`.
   - Testar transições iniciais na tabela: **Enviar** (`CRIADA` → `ENVIADA`), **Cancelar**, e **Excluir** (só aparece e só funciona em `CRIADA`).
   - Testar **Sair (Logout)** (`/logout` invalida a sessão; e no `web.xml` está `<session-timeout>2</session-timeout>`).
2. **Módulo da Comissão (RBAC + Vigência):**
   - Tentar logar com `hsouza` / `123456` → **bloqueado** (`getAtuacaoVigente()` retorna `null` porque o mandato venceu).
   - Logar com `cmendes` / `123456` (Extensão) → mostra só solicitações de Extensão, ajusta nome do documento, informa horas e parecer público/privado → salva no banco (`AVALIADA`) e grava linha nova em `historico_status`.
   - Logar com `tfranca` / `admin123` (Coordenador) → vê todas as solicitações e consegue **Restaurar** uma `CANCELADA`.
   - Logar com `msecretaria` / `123456` (Secretário) → acesso somente leitura.

---

## 6. Perguntas Prováveis na Arguição (Cola Rápida)
- **Qual a diferença entre `persist()` e `merge()` no JPA?**
  - `persist()` insere um objeto novo (ainda sem `id` no banco). `merge()` atualiza um objeto que já existe (ou que veio fora da sessão do `EntityManager`) no banco.
- **Por que `jakarta.servlet-api` está como `providedCompile` no `build.gradle`?**
  - Porque o Apache Tomcat já tem essa biblioteca. Se ela fosse dentro do `.war`, daria conflito com a do servidor.
- **Para que serve o `mappedBy` no `@OneToMany`?**
  - Indica que quem manda na chave estrangeira no banco é o outro lado da relação (`@ManyToOne`), evitando que o Hibernate crie uma tabela intermediária desnecessária.
- **Onde fica a regra de negócio? Na JSP, no Servlet ou no Model?**
  - No **Model** (ex.: `StatusSolicitacao.podeMudarPara()`, `Solicitacao.atualizarStatusPorDiscente()`, `AtuacaoComissao.isVigenteHoje()`). O **Servlet** só recebe a requisição, chama o DAO/Model e manda para a **JSP**, que só exibe os dados com JSTL/EL.
- **Por que o `EntityManager` não é `static` no `DAO`?**
  - Porque no Tomcat várias requisições HTTP rodam ao mesmo tempo (multi-thread). A `EntityManagerFactory` é compartilhada (`static`), mas cada DAO usa seu próprio `EntityManager` para não misturar transações entre usuários.
