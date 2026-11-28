<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="pt-br">
<head>
    <meta charset="UTF-8">
    <title>SGHA - Painel de Avaliação da Comissão</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet">
</head>
<body class="bg-light">

<nav class="navbar navbar-dark bg-dark mb-4">
    <div class="container">
        <span class="navbar-brand">SGHA - Módulo de Gestão</span>
        <span class="navbar-text text-white">
            Perfil: <strong>${atuacaoVigente.perfil} / ${membroLogado.nomeCompleto}</strong>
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

    <!-- Lista de solicitações filtradas pelo perfil da comissão -->
    <h5>Fila de Solicitações (${atuacaoVigente.perfil})</h5>
    <table class="table table-bordered bg-white mb-4">
        <thead class="table-secondary">
            <tr>
                <th>#ID</th>
                <th>Discente</th>
                <th>Documento</th>
                <th>Comissão</th>
                <th>Horas (Sol/Conc)</th>
                <th>Status</th>
                <th>Selecionar</th>
            </tr>
        </thead>
        <tbody>
            <c:forEach var="item" items="${listaSolicitacoes}">
                <tr>
                    <td>#${item.id}</td>
                    <td>${item.discente.nomeCompleto} (${item.discente.matricula})</td>
                    <td>${item.nomeDocumento}</td>
                    <td>${item.tipoHoras}</td>
                    <td>${item.horasSolicitadas}h / ${item.horasConcedidas != null ? item.horasConcedidas : '--'}</td>
                    <td><span class="badge bg-secondary">${item.status}</span></td>
                    <td><a href="loginComissao?id=${item.id}" class="btn btn-sm btn-primary">Abrir</a></td>
                </tr>
            </c:forEach>
        </tbody>
    </table>

    <!-- Formulário Principal de Avaliação -->
    <c:if test="${not empty solicitacaoSelecionada}">
        <div class="card mb-4">
            <div class="card-header">
                Avaliação da Solicitação #${solicitacaoSelecionada.id} — Discente: <strong>${solicitacaoSelecionada.discente.nomeCompleto}</strong> (Status: <strong>${solicitacaoSelecionada.status}</strong>)
            </div>
            <div class="card-body">

                <!-- Alerta Automático de Duplicidade Cruzada -->
                <c:if test="${not empty duplicadas}">
                    <div class="alert alert-warning">
                        <strong>Alerta de Possível Duplicidade Cruzada:</strong> Este discente possui outra(s) solicitação(ões) com documento semelhante:
                        <ul class="mb-0 mt-1">
                            <c:forEach var="dup" items="${duplicadas}">
                                <li>
                                    Solicitação <strong>#${dup.id}</strong> (${dup.tipoHoras}) — Documento: <em>${dup.nomeDocumento}</em> |
                                    Status: <strong>${dup.status}</strong> | Horas Concedidas: <strong>${dup.horasConcedidas != null ? dup.horasConcedidas : 0}h</strong> |
                                    Parecer Anterior: <em>${not empty dup.observacaoParecerPublico ? dup.observacaoParecerPublico : 'Sem parecer'}</em>
                                </li>
                            </c:forEach>
                        </ul>
                    </div>
                </c:if>

                <form action="avaliar" method="POST">
                    <input type="hidden" name="idSolicitacao" value="${solicitacaoSelecionada.id}">

                    <div class="row mb-3">
                        <div class="col-md-6">
                            <label class="form-label">Nome / Título do Documento (Ajustável pela Comissão):</label>
                            <input type="text" class="form-control" name="nomeDocumento" value="${solicitacaoSelecionada.nomeDocumento}">
                        </div>
                        <div class="col-md-3">
                            <label class="form-label">Caminho do Comprovante:</label>
                            <input type="text" class="form-control" value="${solicitacaoSelecionada.caminhoArquivoComprovante}" readonly>
                        </div>
                        <div class="col-md-3">
                            <label class="form-label">Horas Concedidas (Solicitadas: ${solicitacaoSelecionada.horasSolicitadas}h):</label>
                            <input type="number" class="form-control" name="horasConcedidas"
                                   value="${solicitacaoSelecionada.horasConcedidas != null ? solicitacaoSelecionada.horasConcedidas : solicitacaoSelecionada.horasSolicitadas}">
                        </div>
                    </div>

                    <div class="mb-3">
                        <label class="form-label">Observação do Discente:</label>
                        <p class="p-2 bg-light border mb-0">${solicitacaoSelecionada.observacaoDiscente}</p>
                    </div>

                    <div class="mb-3">
                        <label class="form-label">Parecer da Comissão (Público - Visível para o Discente):</label>
                        <textarea class="form-control" name="observacaoParecerPublico" rows="2" required>${solicitacaoSelecionada.observacaoParecerPublico}</textarea>
                    </div>

                    <div class="mb-3">
                        <label class="form-label">Observação Administrativa (Privada - Oculta para o Discente):</label>
                        <textarea class="form-control" name="observacaoAdministrativa" rows="2">${solicitacaoSelecionada.observacaoAdministrativa}</textarea>
                    </div>

                    <c:choose>
                        <c:when test="${atuacaoVigente.perfil == 'SECRETARIO'}">
                            <div class="alert alert-info mb-0">Perfil Secretário possui acesso somente de consulta.</div>
                        </c:when>
                        <c:when test="${solicitacaoSelecionada.status == 'CANCELADA' and atuacaoVigente.perfil == 'COORDENADOR'}">
                            <button type="submit" name="decisao" value="RESTAURAR" class="btn btn-warning">Restaurar Solicitação Cancelada (Prerrogativa do Coordenador)</button>
                        </c:when>
                        <c:otherwise>
                            <button type="submit" name="decisao" value="REJEITAR" class="btn btn-danger">Indeferir / Rejeitar (0h)</button>
                            <button type="submit" name="decisao" value="APROVAR" class="btn btn-success">Emitir Parecer</button>
                        </c:otherwise>
                    </c:choose>
                </form>

                <!-- Trilha de Auditoria (HistoricoStatus) -->
                <hr>
                <h6>Trilha de Auditoria (Histórico de Status)</h6>
                <table class="table table-sm table-bordered mb-0">
                    <thead class="table-light">
                        <tr>
                            <th>Data/Hora</th>
                            <th>Status</th>
                            <th>Responsável / Função</th>
                            <th>Observação / Justificativa</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="h" items="${solicitacaoSelecionada.historicos}">
                            <tr>
                                <td>${h.dataRegistro}</td>
                                <td>${h.status}</td>
                                <td>${h.alteradoPor}</td>
                                <td>${h.observacaoOuParecer}</td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </div>
        </div>
    </c:if>

</div>

</body>
</html>
