# SGHA — Sistema de Gestão de Horas Acadêmicas (Entregável 3)

Projeto Java Web (MVC) estruturado com **Gradle**, **Servlets/JSP (Jakarta EE 10)**, **JPA/Hibernate 6** e **MySQL**.

---

## Pré-requisitos

- **Java 17+**
- **Apache Tomcat 10.1+** (compatível com `jakarta.servlet.*`)
- **MySQL / MariaDB** rodando na porta `3306`

---

## 1. Configuração do Banco de Dados (`persistence.xml`)

O arquivo `src/main/resources/META-INF/persistence.xml` já está configurado para:
- **Banco:** `sgha` (criado automaticamente via `createDatabaseIfNotExist=true`)
- **Usuário:** `root`
- **Senha:** `""` (vazia)
- **Geração do esquema:** `hibernate.hbm2ddl.auto = update` (o Hibernate cria automaticamente as 5 tabelas: `discentes`, `solicitacoes`, `historico_status`, `membros_comissao` e `atuacoes_comissao`)

> Caso seu MySQL utilize outro usuário ou senha, basta alterar as propriedades `jakarta.persistence.jdbc.user` e `jakarta.persistence.jdbc.password` em `src/main/resources/META-INF/persistence.xml`.

As contas pré-cadastradas da comissão são inseridas automaticamente pelo sistema (`MembroComissaoDAO.popularMembrosSeVazio()`) caso a tabela esteja vazia. Também disponibilizamos o script `src/main/resources/dados_iniciais.sql` caso prefira inserir manualmente via phpMyAdmin/MySQL.

---

## 2. Como Importar e Rodar

### Opção A — Pelo Eclipse
1. Vá em **File → Import... → Gradle → Existing Gradle Project**.
2. Selecione esta pasta do projeto e clique em **Finish** (o Gradle baixa automaticamente Hibernate, driver JDBC do MySQL, JSTL e Servlet API).
3. Para testar o modelo e a conexão ORM no console: abra `src/main/java/br/ufrrj/si/web2/util/TesteDominioSGHA.java` → botão direito → **Run As → Java Application**.
4. Para rodar a aplicação web: botão direito no projeto **SGHA** → **Run As → Run on Server** → **Apache Tomcat v10.1**.
5. Acesse: `http://localhost:8080/SGHA/`

### Opção B — Gerar o WAR via Gradle para Tomcat Standalone
Na pasta raiz do projeto:
- **Linux/Mac:** `./gradlew war`
- **Windows:** `gradlew.bat war`

O arquivo gerado em `build/libs/SGHA.war` pode ser copiado diretamente para a pasta `webapps/` do Apache Tomcat 10.1 standalone.

---

## 3. Contas Pré-Cadastradas para Teste

- **Discente:** basta informar qualquer **Nome Completo** e **Matrícula** (cadastra automaticamente no primeiro acesso).
- **Comissões / Gestão:**
  - **Coordenador:** `tfranca` / `admin123` *(vê e avalia todas; restaura canceladas)*
  - **Comissão de Extensão:** `cmendes` / `123456`
  - **Comissão de Atividades Complementares:** `apatricia` / `123456`
  - **Comissão de Estágio:** `rmarques` / `123456`
  - **Secretário (somente consulta):** `msecretaria` / `123456`
  - **Mandato Expirado (teste de bloqueio de vigência):** `hsouza` / `123456`

## 4. Upload de Comprovantes

Os comprovantes enviados via `@MultipartConfig` (`SolicitacaoServlet`) são salvos fora do diretório do Tomcat em `/uploads/sgha/` (ou, caso o usuário do sistema operacional não tenha permissão em `/`, automaticamente em `~/uploads/sgha/`), armazenando no banco apenas o caminho em `caminhoArquivoComprovante`.

