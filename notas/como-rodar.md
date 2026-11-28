# Como Rodar o Projeto (Entregável 3 — Gradle + JPA/Hibernate + MySQL)

## 1. Banco de Dados MySQL (Porta 3306)

O `persistence.xml` está configurado para conectar em:
- **URL**: `jdbc:mysql://localhost:3306/sgha?createDatabaseIfNotExist=true`
- **Usuário**: `root`
- **Senha**: `""` (vazia)

### Opção A — Usando o container MySQL no Docker (já configurado na máquina)
O container `mysql-sgha` já foi criado com `--restart unless-stopped`. Para verificar se está rodando ou iniciá-lo:
```bash
docker start mysql-sgha
```
*(Caso queira recriar do zero: `docker run -d --name mysql-sgha --restart unless-stopped -p 3306:3306 -e MYSQL_ALLOW_EMPTY_PASSWORD=yes -e MYSQL_DATABASE=sgha mysql:8.0`)*

Para inspecionar as tabelas criadas pelo Hibernate via terminal:
```bash
docker exec -it mysql-sgha mysql -uroot sgha -e "SHOW TABLES;"
```

### Opção B — Usando MySQL / XAMPP local
Basta estar com o MySQL rodando na porta `3306` com usuário `root` sem senha. O próprio Hibernate cria o banco `sgha` e as 5 tabelas (`discentes`, `solicitacoes`, `historico_status`, `membros_comissao`, `atuacoes_comissao`) automaticamente graças ao `hibernate.hbm2ddl.auto = update`.

---

## 2. Compilar, Rodar o Teste do Modelo/ORM e Gerar o `.war` via Gradle

Na pasta `raiz/`:

```bash
cd /home/srtetbald/Documentos/faculdade/WEB2/raiz

# 1. Compilar e gerar o arquivo build/libs/SGHA.war
./gradlew clean war

# 2. Rodar o main (TesteDominioSGHA) validando o modelo e a persistência no MySQL
./gradlew rodarTeste
```

---

## 3. Como Importar e Rodar no Eclipse (como Projeto Gradle)

1. Abra o Eclipse.
2. Caso o projeto antigo do Entregável 2 ainda esteja aberto no workspace, clique nele com o botão direito -> **Delete** (*NÃO* marque "Delete project contents on disk") para reimportar como Gradle.
3. Vá em **File -> Import... -> Gradle -> Existing Gradle Project** (ou **General -> Existing Projects into Workspace**, pois já geramos os metadados do Eclipse WTP com `./gradlew eclipse`).
4. Selecione a pasta `/home/srtetbald/Documentos/faculdade/WEB2/raiz` e clique em **Finish**.
5. Para rodar no Tomcat dentro do Eclipse: botão direito no projeto **SGHA** -> **Run As -> Run on Server** -> **Apache Tomcat v10.1**.
6. Acesse: `http://localhost:8080/SGHA/`

---

## 4. Como Fazer Deploy no Tomcat 10.1 Standalone (Fora do Eclipse)

```bash
cp /home/srtetbald/Documentos/faculdade/WEB2/raiz/build/libs/SGHA.war ~/apache-tomcat-10.1.62/webapps/
~/apache-tomcat-10.1.62/bin/startup.sh
```
Acesse: `http://localhost:8080/SGHA/`

---

## 5. Contas Pré-Cadastradas para Teste (Populadas Automaticamente no MySQL)

- **Discente com solicitações de exemplo**:
  - Nome: `Carlos Eduardo da Silva` | Matrícula: `2023019823`
- **Comissões e Gestão**:
  - Coordenador: `tfranca` / `admin123`
  - Secretário (somente consulta): `msecretaria` / `123456`
  - Comissão de Extensão: `cmendes` / `123456`
  - Comissão de Atividades Complementares: `apatricia` / `123456`
  - Comissão de Estágio: `rmarques` / `123456`
  - Mandato Expirado (bloqueado no login): `hsouza` / `123456`
