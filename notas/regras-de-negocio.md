# Regras de Negócio e Onde Foram Implementadas (Entregável 3)

1. **Cadastro automático do discente no primeiro acesso (Persistido no MySQL)**:
   - `DiscenteDAO.buscarOuCriarDiscente()` consulta a matrícula no banco via JPQL; se existir retorna o discente, se não existir faz `DAO.begin()`, `persist(novo)` e `DAO.commit()`.
2. **Sessão de 2 minutos e Logout**:
   - `<session-timeout>2</session-timeout>` no `web.xml` e `LogoutServlet` (`/logout`).
3. **Máquina de estados centralizada e persistida via ORM**:
   - `StatusSolicitacao.podeMudarPara()` valida quais transições são permitidas.
   - `Solicitacao.atualizarStatusPorDiscente()` e `Solicitacao.atualizarStatusPorComissao()` validam antes de trocar o status e adicionam um `HistoricoStatus` na lista `historicos` (persistida em cascata via `@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)`).
   - `SolicitacaoServlet` e `AvaliarServlet` persistem todas as transições no MySQL com `solicitacaoDAO.merge(s)` dentro de transação (`DAO.begin()` / `DAO.commit()`).
4. **Exclusão física permitida apenas em `CRIADA`**:
   - Validado em `SolicitacaoServlet` (`if (s.getStatus() != StatusSolicitacao.CRIADA)` lança exceção) antes de chamar `solicitacaoDAO.remove(s)`, e em `discente.jsp` o botão Excluir só é renderizado quando `s.status == 'CRIADA'`.
5. **Restauração de `CANCELADA` exclusiva do Coordenador**:
   - Validado em `Solicitacao.atualizarStatusPorComissao()` e acionado em `AvaliarServlet` (`decisao = RESTAURAR`), voltando ao `statusAnteriorAoCancelamento`.
6. **Vigência de mandato e 5 perfis com fila filtrada**:
   - `AtuacaoComissao.isVigenteHoje()` e `MembroComissao.getAtuacaoVigente()`.
   - `LoginComissaoServlet` consulta o membro no MySQL via `MembroComissaoDAO.buscarPorUsername()` e bloqueia o login se `getAtuacaoVigente()` for `null`.
   - `SolicitacaoDAO.listarVisiveisPorAtuacao()` oculta `CRIADA` de todas as comissões, oculta `CANCELADA` das comissões comuns e filtra por `atuacao.podeVerTipoHoras()`.
7. **Alerta de duplicidade cruzada**:
   - `SolicitacaoDAO.buscarDuplicadas()` consulta no MySQL outras solicitações do mesmo aluno em qualquer comissão com nome de documento igual ou parecido e exibe o alerta amarelo com pareceres anteriores em `comissao.jsp`.
8. **Parecer Público vs. Observação Administrativa**:
   - `discente.jsp` só exibe `observacaoParecerPublico`; `observacaoAdministrativa` só aparece em `comissao.jsp`.
