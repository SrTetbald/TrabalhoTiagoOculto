<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="pt-br">
<head>
    <meta charset="UTF-8">
    <title>SGHA - Painel do Discente</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet">
</head>
<body class="bg-light">

<nav class="navbar navbar-dark bg-primary mb-4">
    <div class="container">
        <span class="navbar-brand">SGHA - Painel do Discente</span>
        <span class="navbar-text text-white">
            Discente: <strong>${discenteLogado.nomeCompleto}</strong> (Matrícula: ${discenteLogado.matricula})
            | <a href="logout" class="text-warning fw-bold">Sair (Logout)</a>
        </span>
    </div>
</nav>

<div class="container">

    <c:if test="${not empty msg}">
        <div class="alert alert-success">${msg}</div>
    </c:if>
    <c:if test="${not empty erro}">
        <div class="alert alert-danger">${erro}</div>
    </c:if>

    <!-- Resumo consolidado de horas homologadas (CONCLUIDO) -->
    <div class="card mb-3">
        <div class="card-body py-2">
            <strong>Horas Concluídas:</strong>
            Extensão: <span class="badge bg-primary">${discenteLogado.horasExtensao}h</span> |
            Atividades Complementares: <span class="badge bg-info text-dark">${discenteLogado.horasComplementar}h</span> |
            Estágio: <span class="badge bg-success">${discenteLogado.horasEstagio}h</span>
        </div>
    </div>

    <!-- Formulário Principal de Nova Solicitação com Upload (@MultipartConfig) -->
    <div class="card mb-4">
        <div class="card-header">Registrar Nova Solicitação</div>
        <div class="card-body">
            <form action="solicitacao" method="POST" enctype="multipart/form-data">
                <div class="mb-2">
                    <label class="form-label">Comissão / Tipo de Carga Horária:</label>
                    <select name="tipoHoras" class="form-select" required>
                        <option value="EXTENSAO">Comissão de Ações Extensionistas</option>
                        <option value="COMPLEMENTAR">Comissão de Atividades Complementares</option>
                        <option value="ESTAGIO">Comissão de Estágio</option>
                    </select>
                </div>

                <div class="mb-2">
                    <label class="form-label">Nome/Título do Documento Comprovante:</label>
                    <input type="text" name="nomeDocumento" class="form-control" required>
                </div>

                <div class="mb-2">
                    <label class="form-label">Arquivo Comprobatório (PDF, PNG ou JPG):</label>
                    <input type="file" name="arquivoComprovante" class="form-control" accept=".pdf,.png,.jpg,.jpeg" required>
                </div>

                <div class="mb-2">
                    <label class="form-label">Horas Pretendidas:</label>
                    <input type="number" name="horasSolicitadas" class="form-control" min="1" required>
                </div>

                <div class="mb-3">
                    <label class="form-label">Observações Adicionais do Discente:</label>
                    <textarea name="observacaoDiscente" class="form-control" rows="2"></textarea>
                </div>

                <button type="submit" name="acao" value="salvar_rascunho" class="btn btn-secondary">Salvar Rascunho (Criada)</button>
                <button type="submit" name="acao" value="enviar_comissao" class="btn btn-primary">Salvar e Enviar</button>
            </form>
        </div>
    </div>

    <!-- Tabela de Solicitações do Aluno Persistidas no Banco -->
    <h5>Minhas Solicitações</h5>
    <table class="table table-bordered bg-white align-middle">
        <thead class="table-dark">
            <tr>
                <th>#ID</th>
                <th>Nome do Documento</th>
                <th>Caminho do Arquivo Salvo</th>
                <th>Comissão Destino</th>
                <th>Horas (Sol/Conc)</th>
                <th>Status</th>
                <th>Parecer Público</th>
                <th>Ações</th>
            </tr>
        </thead>
        <tbody>
            <c:forEach var="s" items="${discenteLogado.solicitacoes}">
                <tr>
                    <td>#${s.id}</td>
                    <td>${s.nomeDocumento}</td>
                    <td><small>${s.caminhoArquivoComprovante}</small></td>
                    <td>${s.tipoHoras}</td>
                    <td>${s.horasSolicitadas}h / ${s.horasConcedidas != null ? s.horasConcedidas : '--'}</td>
                    <td><span class="badge bg-secondary">${s.status}</span></td>
                    <td>${not empty s.observacaoParecerPublico ? s.observacaoParecerPublico : '-'}</td>
                    <td>
                        <form action="solicitacao" method="POST" class="d-inline">
                            <input type="hidden" name="idSolicitacao" value="${s.id}">

                            <c:if test="${s.status == 'CRIADA'}">
                                <button type="submit" name="acao" value="enviar" class="btn btn-sm btn-primary">Enviar</button>
                                <button type="submit" name="acao" value="cancelar" class="btn btn-sm btn-warning">Cancelar</button>
                                <button type="submit" name="acao" value="excluir" class="btn btn-sm btn-danger">Excluir</button>
                            </c:if>

                            <c:if test="${s.status == 'ENVIADA' or s.status == 'RECURSO'}">
                                <button type="submit" name="acao" value="cancelar" class="btn btn-sm btn-warning">Cancelar</button>
                            </c:if>

                            <c:if test="${s.status == 'AVALIADA'}">
                                <button type="submit" name="acao" value="aceitar" class="btn btn-sm btn-success">Aceitar</button>
                                <button type="submit" name="acao" value="recurso" class="btn btn-sm btn-info">Recurso</button>
                                <button type="submit" name="acao" value="cancelar" class="btn btn-sm btn-warning">Cancelar</button>
                            </c:if>

                            <c:if test="${s.status == 'AVALIADA_APOS_RECURSO'}">
                                <button type="submit" name="acao" value="aceitar" class="btn btn-sm btn-success">Aceitar</button>
                                <button type="submit" name="acao" value="recurso_colegiado" class="btn btn-sm btn-dark">Recurso Colegiado</button>
                                <button type="submit" name="acao" value="cancelar" class="btn btn-sm btn-warning">Cancelar</button>
                            </c:if>
                        </form>
                    </td>
                </tr>
            </c:forEach>
        </tbody>
    </table>
</div>

</body>
</html>
