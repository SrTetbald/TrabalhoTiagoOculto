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

    <!-- Busca de discente por nome ou matrícula (especialmente útil para Secretário e Coordenador) -->
    <form action="loginComissao" method="GET" class="row g-2 mb-3">
        <div class="col-md-6">
            <input type="text" name="buscaDiscente" class="form-control"
                   placeholder="Buscar discente por nome ou matrícula..." value="${buscaDiscente}">
        </div>
        <div class="col-auto">
            <button type="submit" class="btn btn-outline-dark">Buscar</button>
            <c:if test="${not empty buscaDiscente}">
                <a href="loginComissao" class="btn btn-outline-secondary">Limpar</a>
            </c:if>
        </div>
    </form>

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
                    <td>
                        <a href="loginComissao?id=${item.id}<c:if test='${not empty buscaDiscente}'>&buscaDiscente=${buscaDiscente}</c:if>"
                           class="btn btn-sm btn-primary">Abrir</a>
                    </td>
                </tr>
            </c:forEach>
        </tbody>
    </table>

    <!-- Formulário Principal de Avaliação -->
    <c:if test="${not empty solicitacaoSelecionada}">
        <div class="card mb-4">
            <div class="card-header">
                Avaliação da Solicitação #${solicitacaoSelecionada.id} — Discente:
                <strong>${solicitacaoSelecionada.discente.nomeCompleto}</strong> (Status:
                <strong>${solicitacaoSelecionada.status}</strong>)
            </div>
            <div class="card-body">

                <!-- Alerta Automático de Duplicidade Cruzada -->
                <c:if test="${not empty duplicadas}">
                    <div class="alert alert-warning">
                        <strong>Alerta de Possível Duplicidade Cruzada:</strong> Este discente possui
                        outra(s) solicitação(ões) com documento semelhante:
                        <ul class="mb-0 mt-1">
                            <c:forEach var="dup" items="${duplicadas}">
                                <li>
                                    Solicitação <strong>#${dup.id}</strong> (${dup.tipoHoras}) — Documento:
                                    <em>${dup.nomeDocumento}</em> |
                                    Status: <strong>${dup.status}</strong> | Horas Concedidas:
                                    <strong>${dup.horasConcedidas != null ? dup.horasConcedidas : 0}h</strong> |
                                    Parecer Anterior: <em>${not empty dup.observacaoParecerPublico ? dup.observacaoParecerPublico : 'Sem parecer'}</em>
                                    <c:if test="${not empty dup.observacaoAdministrativa}">
                                        | Obs. Adm.: <em>${dup.observacaoAdministrativa}</em>
                                    </c:if>
                                </li>
                            </c:forEach>
                        </ul>
                    </div>
                </c:if>

                <c:set var="podeAvaliar" value="${atuacaoVigente.perfil != 'SECRETARIO'
                    and (solicitacaoSelecionada.status == 'ENVIADA'
                        or solicitacaoSelecionada.status == 'PARECER_PENDENTE'
                        or solicitacaoSelecionada.status == 'RECURSO'
                        or (solicitacaoSelecionada.status == 'RECURSO_COLEGIADO' and atuacaoVigente.perfil == 'COORDENADOR'))}" />

                <form action="avaliar" method="POST">
                    <input type="hidden" name="idSolicitacao" value="${solicitacaoSelecionada.id}">

                    <div class="row mb-3">
                        <div class="col-md-6">
                            <label class="form-label">Nome / Título do Documento (Ajustável pela Comissão):</label>
                            <input type="text" class="form-control" name="nomeDocumento"
                                   value="${solicitacaoSelecionada.nomeDocumento}"
                                   <c:if test="${not podeAvaliar}">readonly</c:if>>
                        </div>
                        <div class="col-md-3">
                            <label class="form-label">Caminho do Comprovante:</label>
                            <input type="text" class="form-control"
                                   value="${solicitacaoSelecionada.caminhoArquivoComprovante}" readonly>
                        </div>
                        <div class="col-md-3">
                            <label class="form-label">Horas Concedidas (Solicitadas: ${solicitacaoSelecionada.horasSolicitadas}h):</label>
                            <input type="number" class="form-control" name="horasConcedidas" min="0"
                                   value="${solicitacaoSelecionada.horasConcedidas != null ? solicitacaoSelecionada.horasConcedidas : solicitacaoSelecionada.horasSolicitadas}"
                                   <c:if test="${not podeAvaliar}">readonly</c:if>>
                        </div>
                    </div>

                    <div class="mb-3">
                        <label class="form-label">Observação do Discente:</label>
                        <p class="p-2 bg-light border mb-0">${solicitacaoSelecionada.observacaoDiscente}</p>
                    </div>

                    <div class="mb-3">
                        <label class="form-label">Parecer da Comissão (Público - Visível para o Discente):</label>
                        <textarea class="form-control" name="observacaoParecerPublico" rows="2"
                                  <c:if test="${not podeAvaliar}">readonly</c:if>
                                  required>${solicitacaoSelecionada.observacaoParecerPublico}</textarea>
                    </div>

                    <div class="mb-3">
                        <label class="form-label">Observação Administrativa (Privada - Oculta para o Discente):</label>
                        <textarea class="form-control" name="observacaoAdministrativa" rows="2"
                                  <c:if test="${not podeAvaliar}">readonly</c:if>>${solicitacaoSelecionada.observacaoAdministrativa}</textarea>
                    </div>

                    <c:choose>
                        <c:when test="${atuacaoVigente.perfil == 'SECRETARIO'}">
                            <div class="alert alert-info mb-0">Perfil Secretário possui acesso somente de consulta.</div>
                        </c:when>
                        <c:when test="${solicitacaoSelecionada.status == 'CANCELADA' and atuacaoVigente.perfil == 'COORDENADOR'}">
                            <button type="submit" name="decisao" value="RESTAURAR" formnovalidate
                                    class="btn btn-warning">Restaurar Solicitação Cancelada (Prerrogativa do Coordenador)</button>
                        </c:when>
                        <c:when test="${solicitacaoSelecionada.status == 'CONCLUIDO'}">
                            <div class="alert alert-secondary mb-2">Solicitação concluída (somente leitura).</div>
                            <c:if test="${atuacaoVigente.perfil == 'COORDENADOR'}">
                                <button type="submit" name="decisao" value="CANCELAR_ADMIN" formnovalidate
                                        class="btn btn-outline-danger btn-sm">Cancelamento Administrativo (Coordenador)</button>
                            </c:if>
                        </c:when>
                        <c:when test="${solicitacaoSelecionada.status == 'RECURSO_COLEGIADO' and atuacaoVigente.perfil != 'COORDENADOR'}">
                            <div class="alert alert-info mb-0">Recurso ao Colegiado aguarda decisão final do Coordenador.</div>
                        </c:when>
                        <c:when test="${solicitacaoSelecionada.status == 'AVALIADA' or solicitacaoSelecionada.status == 'AVALIADA_APOS_RECURSO'}">
                            <div class="alert alert-info mb-0">Parecer já emitido. Aguardando aceite ou recurso do discente.</div>
                        </c:when>
                        <c:when test="${podeAvaliar}">
                            <button type="submit" name="decisao" value="REJEITAR"
                                    class="btn btn-danger">Indeferir / Rejeitar (0h)</button>
                            <button type="submit" name="decisao" value="APROVAR"
                                    class="btn btn-success">Emitir Parecer</button>
                        </c:when>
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
