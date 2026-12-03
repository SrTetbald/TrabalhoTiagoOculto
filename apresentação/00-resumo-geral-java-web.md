# Papo Reto: Como Funciona Servlet, JSP, Sessão, JPA e Gradle no SGHA

Se você não entende bem o que são essas peças de Java Web que estão rodando no projeto, leia este arquivo primeiro. Aqui está a explicação direta de **cada coisa usada no SGHA**, sem enrolação.

---

## 1. O Quadro Geral: O que acontece quando você abre `http://localhost:8080/SGHA/`?

1. **Apache Tomcat** é o programa servidor que fica escutando a porta `8080`. Ele recebe pedidos do navegador (HTTP) e roda o seu código Java.
2. **Gradle (`build.gradle`)** pega seu código Java, suas JSPs e as bibliotecas (Hibernate, driver do MySQL, JSTL) e empacota tudo num arquivo chamado **`SGHA.war`** (que é basicamente um `.zip` que o Tomcat sabe abrir e rodar).
3. Quando o navegador pede uma página ou envia um formulário, o Tomcat chama o **Servlet** certo, o Servlet usa o **DAO** e o **Model** para ler/gravar no **MySQL**, e no final manda uma **JSP** virar HTML e voltar para a tela do usuário.

---

## 2. O que é um Servlet? (`*Servlet.java`)

Um **Servlet** é só uma classe Java comum que herda de `HttpServlet` para conseguir responder pedidos da web.

- **`@WebServlet("/loginComissao")`** (em cima da classe): é o "endereço" dela. Diz para o Tomcat: *"quando o navegador pedir `/SGHA/loginComissao`, execute esta classe"*.
- **Os dois métodos principais:**
  - **`doGet(request, response)`**: roda quando o usuário **abre um link** (`<a href="loginComissao?id=3">`), digita a URL no navegador, ou envia um formulário de busca (`method="GET"`). Os dados vão visíveis na URL depois do `?`.
  - **`doPost(request, response)`**: roda quando o usuário **envia um formulário que altera algo ou manda senha/arquivo** (`method="POST"`). Os dados vão escondidos no corpo do pedido.
- **`request` (`HttpServletRequest`)**: representa o que chegou do navegador.
  - `request.getParameter("username")` → pega o que a pessoa digitou no `<input name="username">`.
  - `request.setAttribute("msg", "Salvo!")` → coloca uma informação temporária no pedido para a JSP mostrar na tela.
- **`response` (`HttpServletResponse`)**: representa a resposta que vai voltar para o navegador.

> **Resumo:** Servlet = o "garçom" da cozinha. Ele recebe o pedido do cliente (`request`), busca/salva na cozinha (`DAO` + `Model`) e devolve o prato pronto (`JSP`).

---

## 3. O que é Sessão (`HttpSession`) vs. `request`?

- **`request` dura 1 segundo (1 clique só):** nasceu quando o usuário clicou no botão, morreu assim que a página terminou de carregar na tela.
  - Por isso usamos `request.setAttribute(...)` para coisas daquela tela específica: `msg`, `erro`, `listaSolicitacoes`, `duplicadas`.
- **`HttpSession` dura enquanto o usuário estiver logado:** o Tomcat cria um cookie no navegador (`JSESSIONID`) para lembrar quem é aquela pessoa entre um clique e outro.
  - `request.getSession(true)` → pega a sessão existente ou **cria uma nova** (usamos na hora do login em `AcessoDiscenteServlet` e `LoginComissaoServlet`).
  - `request.getSession(false)` → pega a sessão **só se já existir**; se não existir ou tiver expirado, devolve `null` (usamos para conferir se a pessoa está logada antes de deixar ela fazer qualquer coisa).
  - Na sessão guardamos: `discenteLogado`, `membroLogado` e `atuacaoVigente`.
- **Timeout de 2 minutos (`web.xml`):**
  - `<session-timeout>2</session-timeout>` manda o Tomcat apagar a sessão automaticamente se o usuário ficar 2 minutos sem clicar em nada.
- **Logout (`LogoutServlet.java`):**
  - `session.invalidate()` apaga a sessão na mesma hora.

---

## 4. `forward` vs. `sendRedirect` (Os dois jeitos de ir para outra página)

Nos Servlets do projeto você vai ver essas duas linhas toda hora. A diferença é simples:

1. **`request.getRequestDispatcher("/discente.jsp").forward(request, response);`**
   - Acontece **por dentro do servidor**, sem avisar o navegador.
   - **Mantém** tudo que você colocou em `request.setAttribute(...)` (como `erro`, `msg`, `listaSolicitacoes`).
   - A URL no navegador continua mostrando o endereço do Servlet (ex.: `/SGHA/acessoDiscente`).

2. **`response.sendRedirect("index.jsp");`**
   - O servidor responde para o navegador: *"vá para `index.jsp`"*, e o navegador faz um pedido novo do zero.
   - **Perde** tudo que estava no `request` (mas **mantém** o que estava na `session`).
   - Usamos quando o usuário não está logado, no `LogoutServlet`, ou quando alguém acessa `/solicitacao` ou `/avaliar` direto pela URL (`doGet`).

---

## 5. O que é JSP, EL (`${...}`) e JSTL (`<c:...>`)?

**JSP** (`.jsp`) é basicamente um arquivo **HTML** que roda no servidor antes de ser enviado para o navegador, permitindo encaixar dados que vieram do Java.

Antigamente o pessoal escrevia Java direto dentro do HTML usando `<% ... %>` (*scriptlets*), mas isso vira bagunça e o professor não permite. No SGHA usamos duas coisas limpas no lugar:

1. **EL — Expression Language (`${...}`):**
   - Serve para imprimir ou testar valores que estão no `request` ou na `session`.
   - Exemplo em `discente.jsp`: `${discenteLogado.nomeCompleto}`
     - O que isso faz por baixo? Procura `"discenteLogado"` na sessão/request e chama automaticamente o método **`getNomeCompleto()`** da classe `Discente`!
     - Outro exemplo: `${discenteLogado.horasExtensao}` chama `discenteLogado.getHorasExtensao()`.

2. **JSTL (`<%@ taglib prefix="c" uri="jakarta.tags.core" %>`):**
   - São tags parecidas com HTML para fazer `if` e `for` sem escrever Java:
   - **`<c:if test="${not empty erro}">`** → só mostra a caixa vermelha de erro se `erro` não estiver vazio.
   - **`<c:forEach var="s" items="${discenteLogado.solicitacoes}">`** → um `for` que percorre cada `Solicitacao` da lista e cria uma linha `<tr>` na tabela.
   - **`<c:choose>` / `<c:when>`** → funciona como `if / else if` (usado em `comissao.jsp` para decidir quais botões aparecem para Secretário, Coordenador ou Comissão).
   - **`<c:set var="podeAvaliar" value="..." />`** → cria uma variável booleana temporária só para evitar repetir a mesma condição nos `readonly` da `comissao.jsp`.

---

## 6. Como funciona o Upload de Arquivo? (`@MultipartConfig` + `Part`)

Um formulário HTML comum só envia texto. Quando tem arquivo junto:
1. Na JSP (`discente.jsp`), o `<form>` precisa ter `method="POST"` e **`enctype="multipart/form-data"`**.
2. No Servlet (`SolicitacaoServlet`), precisa colocar a anotação **`@MultipartConfig`** em cima da classe (definindo tamanho máximo de 5 MB por arquivo e 10 MB por requisição). Sem essa anotação, o Tomcat não consegue ler nem os campos de texto de um formulário `multipart`!
3. No Java, `Part filePart = request.getPart("arquivoComprovante");` pega o arquivo enviado e `filePart.write(...)` grava ele no disco fora do Tomcat (`/uploads/sgha` ou `~/uploads/sgha`). No banco de dados vai só o texto com o caminho (`caminhoArquivoComprovante`).

---

## 7. O que é JPA, Hibernate e ORM? (`model` + `persistence.xml`)

- **ORM (Mapeamento Objeto-Relacional):** é a técnica de ligar classes Java a tabelas do banco de dados. Em vez de você escrever `INSERT INTO solicitacoes...` na mão, você cria um objeto `new Solicitacao()` e manda salvar.
- **JPA (`jakarta.persistence.*`):** é o padrão de anotações do Java para dizer como cada classe vira tabela:
  - `@Entity` e `@Table(name = "solicitacoes")` → diz que a classe vira uma tabela no MySQL.
  - `@Id` + `@GeneratedValue(strategy = GenerationType.IDENTITY)` → chave primária com `AUTO_INCREMENT`.
  - `@ManyToOne` + `@JoinColumn(name = "discente_id")` → chave estrangeira (várias solicitações pertencem a um discente).
  - `@OneToMany(mappedBy = "discente", cascade = CascadeType.ALL, fetch = FetchType.EAGER)` → o outro lado da relação (um discente tem uma lista de solicitações).
    - `mappedBy`: diz *"a chave estrangeira já está do outro lado (`Solicitacao.discente`), não crie tabela extra"*.
    - `cascade = CascadeType.ALL`: se salvar ou apagar a `Solicitacao`, salva ou apaga os `HistoricoStatus` dela junto.
    - `fetch = FetchType.EAGER`: quando carregar a `Solicitacao` (ou `Discente`), já traz a lista junto na hora — assim não dá erro quando o Servlet fecha a conexão antes de abrir a JSP.
  - `@Enumerated(EnumType.STRING)` → salva o nome do enum (`"ENVIADA"`) no banco em vez de número (`1`).
- **Hibernate:** é o motor que lê essas anotações e gera os comandos SQL de verdade para o MySQL.
- **`persistence.xml`:** arquivo de configuração do JPA. Tem o nome da configuração (`"sgha"`), a URL do MySQL, usuário/senha e `hibernate.hbm2ddl.auto = update` (que faz o Hibernate criar as 5 tabelas sozinho quando roda).

---

## 8. O que é o DAO? (`DAO.java`, `EntityManager`, `JPQL`)

**DAO (Data Access Object)** é a camada feita só para conversar com o banco.

- **`EntityManagerFactory` (`static` no `DAO.java`):** é a "fábrica" pesada que lê o `persistence.xml` e conecta no MySQL. Fica `static` para ser criada **uma vez só** na aplicação inteira.
- **`EntityManager` (`manager` no `DAO.java`):** é o gerente que executa operações em uma requisição específica. Cada Servlet dá `new SolicitacaoDAO()`, usa, e fecha no `finally` com `close()` para dois usuários simultâneos não misturarem transações.
- **Transação:** toda gravação/alteração/exclusão no banco precisa ficar entre `begin()` e `commit()` (e `rollback()` no `catch` se der erro, para não salvar nada pela metade).
- **`persist` vs. `merge`:**
  - `persist(obj)` → insere objeto **novo** (`INSERT`).
  - `merge(obj)` → atualiza objeto **que já existe** ou veio desconectado de outro `EntityManager` (`UPDATE`, ou `INSERT` se for novo).
- **JPQL:** parece SQL, mas consulta **classes e atributos Java**, não tabelas:
  - `"select s from Solicitacao s where s.discente.id = :id"` → `Solicitacao` é a classe Java e `discente.id` é o atributo dela.

---

## 9. O que é o Gradle e o `providedCompile`? (`build.gradle`)

- **Gradle** é quem baixa as bibliotecas da internet (Hibernate, driver do MySQL, JSTL) e monta o `SGHA.war` com `./gradlew war`. Sem ele, você teria que baixar dezenas de arquivos `.jar` na mão e jogar no projeto.
- **`implementation`** = bibliotecas que **vão dentro** do `SGHA.war` (Hibernate, MySQL, JSTL), porque o Tomcat não vem com elas.
- **`providedCompile`** = bibliotecas que o **Tomcat 10.1 já tem dentro dele** (`jakarta.servlet-api`, `jakarta.servlet.jsp-api`, `jakarta.el-api`). O Gradle usa só na hora de compilar e **não** coloca dentro do `.war` para não dar conflito de versões no servidor.

