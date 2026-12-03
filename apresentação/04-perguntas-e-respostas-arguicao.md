# Guia de Arguição — Perguntas Prováveis do Professor e Respostas

Como o professor faz perguntas para **todos os integrantes** enquanto testa o sistema e abre os arquivos na tela, todo mundo do grupo deve treinar estas respostas.

---

## 1. MVC, Servlets e JSP

### 1. Como vocês aplicaram o padrão MVC no SGHA?
- **Model (`br.ufrrj.si.web2.model`):** Entidades JPA (`Discente`, `Solicitacao`, `HistoricoStatus`, `MembroComissao`, `AtuacaoComissao`) e enums (`StatusSolicitacao`, `TipoHoras`). Guardam os dados e as regras de negócio (transições de status, vigência de mandato, cálculo de horas).
- **View (`src/main/webapp/*.jsp`):** `index.jsp`, `discente.jsp` e `comissao.jsp`. Só exibem dados e formulários usando EL (`${...}`) e JSTL (`<c:if>`, `<c:forEach>`, `<c:choose>`), sem lógica Java (`<% ... %>`).
- **Controller (`br.ufrrj.si.web2.controller`):** Os Servlets (`AcessoDiscenteServlet`, `SolicitacaoServlet`, `LoginComissaoServlet`, `AvaliarServlet`, `LogoutServlet`) recebem as requisições HTTP, validam a sessão, acionam os DAOs e o Model, preparam os atributos e encaminham para a JSP.

### 2. Qual a diferença entre `request.getRequestDispatcher(...).forward()` e `response.sendRedirect()`? Onde vocês usam cada um?
- **`forward`** acontece **dentro do servidor**: mantém o mesmo `request` (junto com atributos como `${msg}`, `${erro}`, `${listaSolicitacoes}`) e não muda a URL do navegador. Usamos para mandar dados para `index.jsp`, `discente.jsp` e `comissao.jsp`.
- **`sendRedirect`** manda o navegador fazer uma **nova requisição GET** para outra URL (perde atributos de `request`). Usamos quando o usuário não está logado (redireciona para `index.jsp`), no `LogoutServlet` (vai para `index.jsp`), e nos `doGet` de `SolicitacaoServlet` e `AvaliarServlet` (redirecionam para `acessoDiscente` e `loginComissao`).

### 3. Qual a diferença entre `session.setAttribute` e `request.setAttribute`?
- **`request`** dura apenas durante **uma requisição** (ex.: mensagens `msg`, `erro`, `listaSolicitacoes`, `solicitacaoSelecionada`, `duplicadas`).
- **`session`** dura enquanto o usuário estiver logado (ou até expirar em 2 minutos / dar logout). Guardamos na sessão o que identifica quem está logado: `discenteLogado`, `membroLogado` e `atuacaoVigente`.

### 4. Como funciona o `doGet` e o `doPost` nos Servlets de vocês?
- **`doPost`** recebe envios de formulário que alteram estado (login, criar/enviar/cancelar/excluir solicitação, emitir parecer).
- **`doGet`** atende acessos diretos pela URL ou links (`<a>`):
  - No `LogoutServlet`, `doGet` invalida a sessão (`session.invalidate()`).
  - No `LoginComissaoServlet`, `doGet` serve para recarregar a fila quando o usuário busca por discente (`?buscaDiscente=...`) ou clica em **Abrir** (`?id=...`).
  - No `SolicitacaoServlet` e `AvaliarServlet`, `doGet` apenas redireciona para os painéis principais para evitar erro se alguém acessar a URL direto.

### 5. Por que usar JSTL (`jakarta.tags.core`) em vez de `<% ... %>` na JSP?
- Porque scriptlets `<% ... %>` misturam código Java com HTML, quebram o MVC e dificultam manutenção. Com JSTL (`<c:forEach>`, `<c:if>`, `<c:choose>`) e EL (`${s.nomeDocumento}`), a JSP só lê propriedades e renderiza a interface.

---

## 2. Sessão e Upload de Arquivos

### 6. Como funciona o timeout de 2 minutos e o logout?
- No arquivo `WEB-INF/web.xml`, configuramos `<session-config><session-timeout>2</session-timeout></session-config>`. O Tomcat mede em minutos: após 2 minutos sem requisições, a sessão expira e o `request.getSession(false)` passa a retornar `null`, fazendo o Servlet redirecionar para `index.jsp`.
- No botão **Sair (Logout)**, o `LogoutServlet` chama `session.invalidate()`, encerrando a sessão imediatamente.

### 7. Como funciona o upload do comprovante no `SolicitacaoServlet`?
- A classe `SolicitacaoServlet` tem a anotação `@MultipartConfig` definindo `fileSizeThreshold = 1 MB`, `maxFileSize = 5 MB` e `maxRequestSize = 10 MB`, e o `<form>` em `discente.jsp` usa `enctype="multipart/form-data"`.
- No `doPost`, pegamos o arquivo com `Part filePart = request.getPart("arquivoComprovante")`.
- Salvamos em disco fora do Tomcat: primeiro tentamos `/uploads/sgha`; se o usuário do sistema operacional não tiver permissão na raiz `/` (comum no Linux), usamos automaticamente `~/uploads/sgha` (`System.getProperty("user.home")`).
- Geramos um nome único com `matricula + "_" + System.currentTimeMillis() + "_" + nomeOriginal` para um arquivo nunca sobrescrever outro, gravamos com `filePart.write(...)` e salvamos **somente o caminho absoluto** no atributo `caminhoArquivoComprovante` do banco.

### 8. Por que o arquivo é salvo fora da pasta do Tomcat?
- Porque quando fazemos um novo deploy do `.war` (ou reiniciamos/reimplantamos no Tomcat), a pasta da aplicação dentro de `webapps/` pode ser apagada e recriada. Salvando fora do container, os comprovantes dos alunos não se perdem.

---

## 3. JPA, Hibernate e Camada DAO

### 9. Como as classes Java viram tabelas no MySQL?
- Cada classe do modelo tem `@Entity` e `@Table(name = "...")`.
- As chaves primárias têm `@Id` e `@GeneratedValue(strategy = GenerationType.IDENTITY)` (que usa `AUTO_INCREMENT` do MySQL).
- Em `persistence.xml`, definimos a unidade `"sgha"`, as classes mapeadas, a URL JDBC do MySQL e `<property name="hibernate.hbm2ddl.auto" value="update" />`, que faz o Hibernate criar e atualizar automaticamente as 5 tabelas (`discentes`, `solicitacoes`, `historico_status`, `membros_comissao`, `atuacoes_comissao`).

### 10. Para que servem `@ManyToOne`, `@OneToMany` e `mappedBy`?
- Exemplo: um `Discente` tem várias `Solicitacao` (`@OneToMany`), e cada `Solicitacao` pertence a um `Discente` (`@ManyToOne`).
- O `@JoinColumn(name = "discente_id")` no lado `@ManyToOne` cria a chave estrangeira na tabela `solicitacoes`.
- O `mappedBy = "discente"` no lado `@OneToMany` avisa o JPA que a chave estrangeira já está mapeada no atributo `discente` da classe `Solicitacao` (evita criar uma tabela intermediária de junção desnecessária).

### 11. O que faz `cascade = CascadeType.ALL` e `orphanRemoval = true` em `Solicitacao.historicos`?
- `CascadeType.ALL` faz com que, ao salvar (`persist`/`merge`) ou excluir (`remove`) uma `Solicitacao`, o Hibernate automaticamente salve ou exclua todos os `HistoricoStatus` da lista `historicos` dela — não precisamos chamar um `HistoricoStatusDAO` separado para cada entrada de auditoria.
- `orphanRemoval = true` garante que, se um `HistoricoStatus` fosse removido da lista da solicitação, ele também seria removido do banco.

### 12. Por que vocês colocaram `fetch = FetchType.EAGER` nas listas (`solicitacoes`, `historicos`, `atuacoes`)?
- Por padrão, `@OneToMany` é `LAZY` (só carrega do banco quando acessa a lista). Como os Servlets fecham o `EntityManager` no bloco `finally` (`dao.close()`) **antes** de encaminhar para a JSP, uma lista `LAZY` daria `LazyInitializationException` na hora que a JSP tentasse ler `${solicitacaoSelecionada.historicos}`. Com `EAGER`, a lista já vem carregada junto com a entidade.

### 13. Por que usar `@Enumerated(EnumType.STRING)`?
- Porque o padrão do JPA é `ORDINAL` (salva `0, 1, 2...` no banco). Se alguém reordenar ou adicionar um valor no enum `StatusSolicitacao`, os números no banco ficariam errados. Com `STRING`, o MySQL grava o texto (`"ENVIADA"`, `"COORDENADOR"`, `"EXTENSAO"`), o que também facilita ler direto no banco.

### 14. Qual a diferença entre `persist()` e `merge()` no `DAO`?
- **`persist(obj)`**: usado para objetos **novos** (sem `id` no banco); passa o objeto a ser gerenciado pelo `EntityManager` e gera `INSERT`. (Ex.: `DiscenteDAO.buscarOuCriarDiscente`, `MembroComissaoDAO`).
- **`merge(obj)`**: usado para atualizar um objeto que já existe no banco ou que está **detached** (veio de outra requisição/sessão ou de outro `EntityManager`). Ele copia o estado para uma instância gerenciada e gera `UPDATE` (ou `INSERT` se ainda não tiver `id`, como usamos no `SolicitacaoServlet` ao salvar `nova`).

### 15. Por que `EntityManagerFactory` é `static` no `DAO`, mas `EntityManager` NÃO é `static`?
- A `EntityManagerFactory` é pesada para criar e é *thread-safe*, então fica `static` e é criada uma única vez para toda a aplicação (`"sgha"`).
- Já o `EntityManager` (`manager`) representa uma conexão/unidade de trabalho e **não é thread-safe**. Como o Tomcat atende várias requisições simultâneas em threads diferentes, cada DAO cria seu próprio `EntityManager` no construtor (`open()`) e fecha ao final da requisição (`close()`), evitando misturar transações entre usuários.

### 16. Como funciona aquele código com `ParameterizedType` dentro do `DAO.find()` e `DAO.findAll()`?
- Como `DAO<T>` é genérico, em Java o tipo `T` sofre *type erasure* em tempo de execução. Mas nas subclasses concretas (`public class SolicitacaoDAO extends DAO<Solicitacao>`), a superclasse genérica fica registrada na assinatura da classe.
- Usando Reflection (`getClass().getGenericSuperclass()` → `ParameterizedType` → `getActualTypeArguments()[0]`), o `DAO` descobre automaticamente que `T` é `Solicitacao.class` e monta `em.find(Solicitacao.class, chave)` ou `"select x from Solicitacao x"`.

---

## 4. Regras de Negócio e Arquitetura

### 17. Onde a máquina de estados é validada? E se alguém mandar um parâmetro adulterado no formulário?
- Mesmo que a JSP esconda os botões que não fazem sentido para o status atual, alguém poderia tentar forjar um `POST` alterando `acao` ou `idSolicitacao`.
- Por isso, a validação real está no **Model**: `StatusSolicitacao.podeMudarPara()` define as transições válidas, e `Solicitacao.atualizarStatusPorDiscente()` / `atualizarStatusPorComissao()` validam quem pode fazer a transição e lançam `IllegalStateException` se for ilegal (fazendo `rollback()` no Servlet).
- Além disso, o `SolicitacaoServlet` verifica `s.getDiscente().getId().equals(discenteSessao.getId())` para impedir que um aluno altere solicitação de outro, e o `LoginComissaoServlet` só permite abrir um `?id=` se ele estiver na lista filtrada do perfil logado.

### 18. Como funciona o controle de vigência de mandato se um professor mudar de cargo?
- Separamos a pessoa (`MembroComissao`) do cargo/período (`AtuacaoComissao`) em uma relação `1:N` (`@OneToMany`).
- Se um docente sai da comissão, depois vira Coordenador e depois volta para a comissão, ele mantém o mesmo `MembroComissao` e ganha novas linhas na tabela `atuacoes_comissao`, cada uma com `perfil`, `dataInicio`, `dataValidade` e `ativo`.
- Na hora do login (`LoginComissaoServlet`), `membro.getAtuacaoVigente()` procura uma atuação onde `isVigenteHoje()` seja `true`. Se todas estiverem expiradas (como `hsouza`) ou `ativo = false`, o login é recusado.
- Na auditoria (`HistoricoStatus`), guardamos a referência à `AtuacaoComissao` e o texto `Nome (PERFIL)` para nunca perder quem deu o parecer e em qual função estava naquela data.

### 19. Como funciona a proteção contra exclusão indevida?
- A exclusão física (`solicitacaoDAO.remove(s)`) só existe no `SolicitacaoServlet` quando `acao` é `"excluir"` e `s.getStatus() == StatusSolicitacao.CRIADA`. Em qualquer outro status (`ENVIADA`, `AVALIADA`, `CONCLUIDO`, etc.), lança exceção e só é permitido cancelar (`CANCELADA`).

### 20. Como funciona o Alerta de Duplicidade Cruzada?
- Em `SolicitacaoDAO.buscarDuplicadas(Solicitacao atual)`, buscamos **todas** as solicitações do mesmo `discente.id` no banco (independentemente da comissão/`tipoHoras`, por isso é cruzada entre Extensão, Complementares e Estágio).
- Descartamos a própria solicitação (`!outra.getId().equals(atual.getId())`) e rascunhos não enviados (`CRIADA`).
- Comparamos `nomeDocumento` em minúsculas (`equals` ou `contains`). Se houver coincidência, o Servlet passa a lista `duplicadas` para `comissao.jsp`, que mostra um alerta amarelo com os dados, horas concedidas e pareceres anteriores daquelas solicitações.

### 21. Como garantem que a Observação Administrativa nunca vaze para o discente?
- Na classe `Solicitacao`, existem dois atributos separados: `observacaoParecerPublico` e `observacaoAdministrativa`.
- Em `discente.jsp`, apenas `${s.observacaoParecerPublico}` é renderizado. Já em `comissao.jsp`, ambos os campos são exibidos (inclusive no alerta de duplicidade cruzada para orientar outras comissões).

### 22. O que faz o `providedCompile` no `build.gradle` e como o WAR roda no Tomcat standalone?
- `providedCompile` diz ao Gradle: *"use `jakarta.servlet-api`, `jakarta.servlet.jsp-api` e `jakarta.el-api` para compilar o código Java, mas **não** coloque esses `.jar` dentro de `WEB-INF/lib` do `SGHA.war`"*.
- Isso é essencial porque o Tomcat 10.1 já possui essas APIs nativamente. Se fossem duplicadas dentro do `.war`, daria conflito de `ClassLoader` ao subir no Tomcat standalone. Já o Hibernate, o driver do MySQL e o JSTL vão empacotados dentro do `.war` via `implementation`.

