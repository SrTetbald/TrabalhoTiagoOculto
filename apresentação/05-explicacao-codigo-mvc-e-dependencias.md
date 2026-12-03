# Explicação das Partes Principais do Código, MVC e Dependências

Este material é o guia de estudo para quando o professor abrir o código na tela e perguntar: **"Como funciona o MVC aqui?", "O que esse trecho faz?" e "Quem depende de quem?"**.

---

## 1. Como o Padrão MVC Funciona no SGHA

No projeto, cada camada tem uma responsabilidade bem separada e **nenhuma camada pula a outra sem necessidade**:

- **View (`src/main/webapp/*.jsp`) — Só apresenta e coleta dados:**
  - Não instancia DAO, não abre conexão com banco e não tem código Java (`<% ... %>`).
  - Só lê objetos colocados no `request` ou `session` usando **EL (`${...}`)** e **JSTL (`<c:if>`, `<c:forEach>`, `<c:choose>`)**, e envia formulários HTML para os Servlets.
- **Controller (`br.ufrrj.si.web2.controller`) — Recebe o HTTP e coordena o fluxo:**
  - Os Servlets leem parâmetros (`request.getParameter`, `request.getPart`), checam se há usuário logado na `HttpSession`, chamam os **DAOs** e os métodos de negócio do **Model**, definem atributos de resposta (`request.setAttribute`) e encaminham para uma JSP (`forward`) ou redirecionam (`sendRedirect`).
- **Model (`br.ufrrj.si.web2.model`) — Guarda os dados e as regras de negócio:**
  - São classes POJO mapeadas com JPA (`@Entity`) e enums.
  - É aqui que moram as regras: máquina de estados (`StatusSolicitacao`, `Solicitacao`), vigência do mandato (`AtuacaoComissao`, `MembroComissao`), auditoria (`HistoricoStatus`) e soma de horas concluídas (`Discente`).
- **DAO (`br.ufrrj.si.web2.dao`) — Faz a ponte entre o Model e o MySQL:**
  - Isola o JPA/Hibernate (`EntityManager`, transações e JPQL) para que nem o Model nem os Servlets precisem escrever SQL/JPQL espalhado.

### Exemplo Completo de uma Requisição MVC (Passo a Passo)
Quando o aluno clica em **Aceitar** em uma solicitação `AVALIADA`:
1. **View (`discente.jsp`):** O `<form action="solicitacao" method="POST">` envia `idSolicitacao` e `acao=aceitar`.
2. **Controller (`SolicitacaoServlet.doPost`):** Valida `discenteLogado` na sessão, usa `SolicitacaoDAO.find(id)` para buscar a `Solicitacao` no MySQL e verifica se pertence ao aluno logado.
3. **Model (`Solicitacao.atualizarStatusPorDiscente`):** Consulta `StatusSolicitacao.podeMudarPara(ACEITA)`, muda para `ACEITA`, gera o `HistoricoStatus` e, pela regra de negócio, já avança para `CONCLUIDO` com um segundo `HistoricoStatus`.
4. **DAO (`SolicitacaoDAO.merge` + `commit`):** O Hibernate gera os `UPDATE` na tabela `solicitacoes` e os `INSERT` em `historico_status` (por causa do `CascadeType.ALL`).
5. **Controller → View:** O Servlet recarrega a lista do aluno na sessão, coloca a mensagem `"Parecer aceito!..."` no `request` e faz `forward` para `/discente.jsp`, que mostra a tabela atualizada e soma as horas no painel superior.

---

## 2. Mapa de Dependências ("Quem Depende de Quem")

Regra geral de dependência entre pacotes (fluxo de cima para baixo):

```
View (*.jsp) ──(HTTP)──▶ Controller (*Servlet) ──▶ DAO (*DAO) ──▶ Model (Entidades/Enums)
                              │                                       ▲
                              └─────────────(instancia/chama)─────────┘
```

> **Importante:** o **Model não depende** de Servlet, nem de JSP, nem de DAO. Ele é puro domínio Java + anotações JPA (`jakarta.persistence.*`). Isso facilita testar tudo isolado no `TesteDominioSGHA`.

### Tabela Arquivo por Arquivo (O que faz e de quem depende)

#### Camada View (`src/main/webapp/`)
| Arquivo | Depende de (quem ele chama) | Quem passa dados para ele |
|---|---|---|
| `index.jsp` | Envia POST para `/acessoDiscente` (`AcessoDiscenteServlet`) e `/loginComissao` (`LoginComissaoServlet`). | Recebe `erroLogin` do `request` quando há falha no acesso. |
| `discente.jsp` | Envia POST para `/solicitacao` (`SolicitacaoServlet`) e GET para `/logout` (`LogoutServlet`). Lê getters de `Discente` e `Solicitacao` via EL. | Recebe `discenteLogado` (`session`), `msg` e `erro` (`request`) de `AcessoDiscenteServlet` e `SolicitacaoServlet`. |
| `comissao.jsp` | Envia GET para `/loginComissao` e `/logout`; envia POST para `/avaliar` (`AvaliarServlet`). Lê getters de `MembroComissao`, `AtuacaoComissao`, `Solicitacao` e `HistoricoStatus` via EL. | Recebe `membroLogado` e `atuacaoVigente` (`session`), além de `listaSolicitacoes`, `solicitacaoSelecionada`, `duplicadas`, `buscaDiscente`, `msg` e `erro` (`request`). |

#### Camada Controller (`br.ufrrj.si.web2.controller`)
| Classe | URL | Depende de | Encaminha / Redireciona para |
|---|---|---|---|
| `AcessoDiscenteServlet` | `/acessoDiscente` | `DiscenteDAO`, `SolicitacaoDAO`, `Discente`, `Solicitacao` | `index.jsp` (erro/sem sessão) ou `discente.jsp` |
| `SolicitacaoServlet` | `/solicitacao` | `DiscenteDAO`, `SolicitacaoDAO`, `Discente`, `Solicitacao`, `StatusSolicitacao`, `TipoHoras` | `index.jsp` (sem sessão), `acessoDiscente` (`doGet`) ou `discente.jsp` |
| `LoginComissaoServlet` | `/loginComissao` | `MembroComissaoDAO`, `SolicitacaoDAO`, `MembroComissao`, `AtuacaoComissao`, `Solicitacao` | `index.jsp` (erro/expirado/sem sessão) ou `comissao.jsp` |
| `AvaliarServlet` | `/avaliar` | `SolicitacaoDAO`, `AtuacaoComissao`, `Solicitacao`, `StatusSolicitacao` | `index.jsp` (sem sessão), `loginComissao` (`doGet`) ou `comissao.jsp` |
| `LogoutServlet` | `/logout` | Apenas API de Servlet (`HttpSession`) — **não usa DAO nem Model** | `index.jsp` (`sendRedirect`) |

#### Camada DAO (`br.ufrrj.si.web2.dao`)
| Classe | Depende de | Responsabilidade principal |
|---|---|---|
| `DAOInterface<T>` | Nenhuma (interface Java pura) | Contrato básico: `persist`, `remove`, `merge`, `refresh`. |
| `DAO<T>` | `DAOInterface<T>`, `jakarta.persistence.*`, `persistence.xml` (`"sgha"`) | Gerencia `EntityManagerFactory` (estática), `EntityManager` (por instância), transações e queries genéricas via Reflection. |
| `DiscenteDAO` | `DAO<Discente>`, `Discente` | Busca por matrícula e cria automaticamente no 1º acesso. |
| `MembroComissaoDAO` | `DAO<MembroComissao>`, `MembroComissao`, `AtuacaoComissao`, `PerfilComissao` | Busca por `username` e popula as 6 contas iniciais se a tabela estiver vazia. |
| `SolicitacaoDAO` | `DAO<Solicitacao>`, `Solicitacao`, `AtuacaoComissao`, `PerfilComissao`, `StatusSolicitacao` | Lista por aluno, filtra fila por perfil/busca e detecta duplicidade cruzada. |
| `AtuacaoComissaoDAO` | `DAO<AtuacaoComissao>`, `AtuacaoComissao` | DAO especializado para `AtuacaoComissao`. |
| `HistoricoStatusDAO` | `DAO<HistoricoStatus>`, `HistoricoStatus` | DAO especializado para `HistoricoStatus`. |

#### Camada Model (`br.ufrrj.si.web2.model`)
| Classe / Enum | Depende de | O que representa |
|---|---|---|
| `TipoHoras` | Nenhuma | Enum: `EXTENSAO`, `COMPLEMENTAR`, `ESTAGIO`. |
| `StatusSolicitacao` | Nenhuma (apenas de si mesmo) | Enum dos 10 status + método `podeMudarPara(...)` (máquina de estados). |
| `Discente` | `Solicitacao`, `TipoHoras`, `StatusSolicitacao`, JPA | Tabela `discentes` + cálculo de horas concluídas por tipo. |
| `AtuacaoComissao` | `MembroComissao`, `TipoHoras`, JPA (contém enum `PerfilComissao`) | Tabela `atuacoes_comissao` + vigência (`isVigenteHoje`) + permissão por tipo (`podeVerTipoHoras`). |
| `MembroComissao` | `AtuacaoComissao`, JPA | Tabela `membros_comissao` + busca do mandato ativo (`getAtuacaoVigente`). |
| `HistoricoStatus` | `Solicitacao`, `StatusSolicitacao`, `AtuacaoComissao`, JPA | Tabela `historico_status` (trilha de auditoria). |
| `Solicitacao` | `Discente`, `TipoHoras`, `StatusSolicitacao`, `HistoricoStatus`, `AtuacaoComissao` (`PerfilComissao`), JPA | Tabela `solicitacoes` + validação das transições do discente e da comissão. |

#### Utilitário (`br.ufrrj.si.web2.util`)
| Classe | Depende de | O que faz |
|---|---|---|
| `TesteDominioSGHA` | `DiscenteDAO`, `MembroComissaoDAO`, `SolicitacaoDAO` e todo o `model` | Testa o domínio em memória e a persistência real no MySQL via `main`. |

---

## 3. Explicação das Partes Principais do Código (Trecho por Trecho)

Abaixo estão os trechos que mais chamam atenção se o professor abrir os arquivos durante a apresentação:

### A) `DAO.java` — Como o DAO genérico funciona sem repetir código
1. **`EntityManagerFactory` estática vs. `EntityManager` por instância:**
   - `private static EntityManagerFactory factory;` é criada uma vez só para a unidade `"sgha"` (`Persistence.createEntityManagerFactory("sgha")`), porque criar fábrica de conexões é pesado.
   - `protected EntityManager manager;` é criado por instância (`open()`), porque cada requisição no Tomcat roda em uma thread diferente e o `EntityManager` não pode ser compartilhado entre threads. Os Servlets sempre chamam `dao.close()` no bloco `finally`.
2. **Reflection no `find(Object chave)` e `findAll()`:**
   ```java
   Class<T> type = (Class<T>) ((ParameterizedType) this.getClass()
           .getGenericSuperclass()).getActualTypeArguments()[0];
   ```
   - Quando `SolicitacaoDAO` herda de `DAO<Solicitacao>`, esse código lê a classe parametrizada (`Solicitacao.class`) em tempo de execução para montar o `manager.find(type, chave)` e o JPQL `"select x from " + type.getSimpleName() + " x"`.
3. **`remove(T obj)` e `commit()`:**
   - Antes de remover, `remove()` checa `if (!em.contains(obj)) obj = em.merge(obj);` porque o JPA só remove objetos que estejam **gerenciados** (*managed*) pelo `EntityManager` atual.
   - No `commit()`, após confirmar a transação, ele chama `getManager().clear()` para evitar que o cache de 1º nível segure objetos antigos em memória.

### B) `StatusSolicitacao.java` e `Solicitacao.java` — A Máquina de Estados
1. **`StatusSolicitacao.podeMudarPara(StatusSolicitacao novoStatus)`:**
   - Funciona como a "tabela de regras" centralizada: dado o status atual (`this`), retorna `true` apenas se o `novoStatus` for um próximo passo válido (ex.: `CRIADA` só vai para `ENVIADA` ou `CANCELADA`; `CONCLUIDO` só aceita `CANCELADA`).
2. **`Solicitacao.atualizarStatusPorDiscente(...)`:**
   - Se a solicitação ainda está em `CRIADA` sem histórico, cria o registro inicial `CRIADA`.
   - Bloqueia se já estiver `CANCELADA` ou `CONCLUIDO`, e bloqueia status exclusivos da comissão (`AVALIADA`, `AVALIADA_APOS_RECURSO`, `PARECER_PENDENTE`).
   - Chama `this.status.podeMudarPara(novoStatus)`. Se for `CANCELADA`, guarda o status anterior em `statusAnteriorAoCancelamento`.
   - Cria o `HistoricoStatus` com o nome do discente e adiciona em `this.historicos`.
   - Se `novoStatus == StatusSolicitacao.ACEITA`, já finaliza automaticamente mudando `this.status = StatusSolicitacao.CONCLUIDO` e gravando um segundo `HistoricoStatus`.
3. **`Solicitacao.atualizarStatusPorComissao(..., AtuacaoComissao atuacao)`:**
   - Exige `atuacao != null && atuacao.isVigenteHoje()` e bloqueia `PerfilComissao.SECRETARIO`.
   - Trata as 3 regras especiais de autoridade:
     - Se `this.status == CANCELADA`: **só `COORDENADOR`** pode restaurar.
     - Se `this.status == RECURSO_COLEGIADO`: **só `COORDENADOR`** pode decidir.
     - Se `this.status == CONCLUIDO`: **só `COORDENADOR`** pode fazer cancelamento administrativo.
   - Valida `atuacao.podeVerTipoHoras(this.tipoHoras)` (uma comissão não avalia solicitação de outra) e `this.status.podeMudarPara(novoStatus)`.
   - Grava o `HistoricoStatus` passando a `atuacao` (que registra `NomeCompleto (PERFIL)`).

### C) `MembroComissao.java` e `AtuacaoComissao.java` — Vigência de Mandatos
- Por que existem duas classes? Porque **uma pessoa (`MembroComissao`) pode exercer vários cargos em épocas diferentes (`AtuacaoComissao`)** — ex.: ser da comissão hoje, virar coordenador depois, sair e voltar no futuro — sem perder o histórico de quem emitiu cada parecer.
- `AtuacaoComissao.isVigenteHoje()` verifica 3 coisas: `ativo == true`, `!hoje.isBefore(dataInicio)` e `(dataValidade == null || !hoje.isAfter(dataValidade))`.
- `MembroComissao.getAtuacaoVigente()` percorre a lista `atuacoes` e devolve a atuação vigente atual (ou `null`, que faz o `LoginComissaoServlet` barrar o login).

### D) `SolicitacaoDAO.java` — Visibilidade e Duplicidade Cruzada
1. **`listarPorPerfil(AtuacaoComissao atuacao, String buscaDiscente)`:**
   - Pega as solicitações e aplica os filtros de regra de negócio:
     - Pula `CRIADA` (rascunho só do discente).
     - Pula `CANCELADA` se não for `COORDENADOR` nem `SECRETARIO`.
     - Pula se `!atuacao.podeVerTipoHoras(s.getTipoHoras())`.
     - Se houver texto em `buscaDiscente`, filtra por nome ou matrícula do discente (case-insensitive).
2. **`buscarDuplicadas(Solicitacao atual)`:**
   - Chama `listarPorDiscente(atual.getDiscente().getId())` — ou seja, traz solicitações do mesmo aluno **em qualquer comissão** (Extensão, Complementares ou Estágio).
   - Ignora a própria solicitação (`!outra.getId().equals(atual.getId())`) e rascunhos `CRIADA`.
   - Compara os títulos em minúsculas (`equals` ou `contains`). Se bater, adiciona na lista `duplicadas` para o alerta amarelo em `comissao.jsp`.

### E) `SolicitacaoServlet.java` — Upload e Ações do Discente
- `@MultipartConfig` habilita o Servlet a receber formulários `multipart/form-data` (tanto quando vem arquivo quanto quando vem só os botões da tabela).
- Para salvar o arquivo:
  ```java
  File pastaUploads = new File("/uploads/sgha");
  if (!pastaUploads.exists() && !pastaUploads.mkdirs()) {
      pastaUploads = new File(System.getProperty("user.home"), "uploads/sgha");
      pastaUploads.mkdirs();
  }
  ```
  Tenta salvar fora do Tomcat em `/uploads/sgha` (como no exemplo do enunciado) e faz fallback para `~/uploads/sgha` se o usuário do sistema não tiver permissão em `/`.
- O nome do arquivo ganha o prefixo `matricula + "_" + System.currentTimeMillis() + "_"` para evitar colisão entre envios diferentes, e no banco (`caminhoArquivoComprovante`) vai apenas a String do caminho absoluto.
- Para ações em solicitação já existente, sempre valida `s.getDiscente().getId().equals(discenteSessao.getId())` (impede um discente de mexer na solicitação de outro) e só chama `solicitacaoDAO.remove(s)` quando `s.getStatus() == StatusSolicitacao.CRIADA`.

### F) `LoginComissaoServlet.java` e `AvaliarServlet.java` — Fluxo da Comissão
- **`LoginComissaoServlet.doPost()`:** chama `membroDAO.popularMembrosSeVazio()`, confere usuário e senha, e checa `membro.getAtuacaoVigente()`. Se estiver tudo válido, coloca `membroLogado` e `atuacaoVigente` na `session` e chama `carregarTelaComissao()`.
- **`carregarTelaComissao()`:** além de carregar `listaSolicitacoes`, quando recebe `?id=...` na URL, procura esse `id` **dentro da `lista` já filtrada pelo perfil**. Isso impede que alguém da Comissão de Extensão abra manualmente pela URL (`?id=5`) uma solicitação de Estágio ou um rascunho `CRIADA`.
- **`AvaliarServlet.doPost()`:** trata 3 caminhos:
  1. `RESTAURAR`: pega `statusAnteriorAoCancelamento` e chama `atualizarStatusPorComissao(...)` (que exige `COORDENADOR`).
  2. `CANCELAR_ADMIN`: envia uma solicitação `CONCLUIDO` para `CANCELADA` (também exige `COORDENADOR`).
  3. `APROVAR` / `REJEITAR`: atualiza `nomeDocumento` (se editado), `observacaoParecerPublico`, `observacaoAdministrativa` e `horasConcedidas` (`0` se `REJEITAR`). Decide o `novoStatus` conforme o estado atual:
     - `ENVIADA` / `PARECER_PENDENTE` → `AVALIADA`
     - `RECURSO` → `AVALIADA_APOS_RECURSO`
     - `RECURSO_COLEGIADO` → `CONCLUIDO`
  - Tudo roda dentro de `begin()` ... `merge(s)` ... `commit()`, com `rollback()` no `catch` se o Model lançar exceção.

