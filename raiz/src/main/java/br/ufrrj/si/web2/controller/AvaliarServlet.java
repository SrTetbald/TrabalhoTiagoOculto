package br.ufrrj.si.web2.controller;

import java.io.IOException;
import java.util.List;

import br.ufrrj.si.web2.dao.SolicitacaoDAO;
import br.ufrrj.si.web2.model.AtuacaoComissao;
import br.ufrrj.si.web2.model.Solicitacao;
import br.ufrrj.si.web2.model.StatusSolicitacao;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/avaliar")
public class AvaliarServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("atuacaoVigente") == null) {
            response.sendRedirect("index.jsp");
            return;
        }

        AtuacaoComissao atuacao = (AtuacaoComissao) session.getAttribute("atuacaoVigente");
        Long id = Long.valueOf(request.getParameter("idSolicitacao"));
        String decisao = request.getParameter("decisao");

        SolicitacaoDAO solicitacaoDAO = new SolicitacaoDAO();
        try {
            Solicitacao s = solicitacaoDAO.find(id);

            if (s != null) {
                solicitacaoDAO.begin();

                if ("RESTAURAR".equals(decisao)) {
                    StatusSolicitacao anterior = s.getStatusAnteriorAoCancelamento();
                    if (anterior == null) {
                        anterior = StatusSolicitacao.ENVIADA;
                    }
                    s.atualizarStatusPorComissao(anterior, "Solicitação restaurada pelo Coordenador.", atuacao);
                    solicitacaoDAO.merge(s);
                    solicitacaoDAO.commit();
                    request.setAttribute("msg", "Solicitação #" + id + " restaurada para " + anterior + ".");
                } else if ("CANCELAR_ADMIN".equals(decisao)) {
                    s.atualizarStatusPorComissao(StatusSolicitacao.CANCELADA,
                            "Cancelamento administrativo realizado pelo Coordenador.", atuacao);
                    solicitacaoDAO.merge(s);
                    solicitacaoDAO.commit();
                    request.setAttribute("msg", "Solicitação #" + id + " cancelada administrativamente.");
                } else {
                    String nomeDoc = request.getParameter("nomeDocumento");
                    if (nomeDoc != null && !nomeDoc.trim().isEmpty()) {
                        s.setNomeDocumento(nomeDoc.trim());
                    }
                    s.setObservacaoParecerPublico(request.getParameter("observacaoParecerPublico"));
                    s.setObservacaoAdministrativa(request.getParameter("observacaoAdministrativa"));

                    if ("REJEITAR".equals(decisao)) {
                        s.setHorasConcedidas(0);
                    } else {
                        s.setHorasConcedidas(Integer.valueOf(request.getParameter("horasConcedidas")));
                    }

                    StatusSolicitacao novoStatus = StatusSolicitacao.AVALIADA;
                    if (s.getStatus() == StatusSolicitacao.RECURSO) {
                        novoStatus = StatusSolicitacao.AVALIADA_APOS_RECURSO;
                    } else if (s.getStatus() == StatusSolicitacao.RECURSO_COLEGIADO) {
                        novoStatus = StatusSolicitacao.CONCLUIDO;
                    }

                    s.atualizarStatusPorComissao(novoStatus, "Parecer registrado pela comissão.", atuacao);
                    solicitacaoDAO.merge(s);
                    solicitacaoDAO.commit();
                    request.setAttribute("msg", "Parecer salvo na solicitação #" + id + ".");
                }
            }

            // Recarrega a lista e a solicitacao selecionada para a tela da comissao
            List<Solicitacao> lista = solicitacaoDAO.listarPorPerfil(atuacao);
            request.setAttribute("listaSolicitacoes", lista);
            Solicitacao atualizada = solicitacaoDAO.find(id);
            request.setAttribute("solicitacaoSelecionada", atualizada);
            if (atualizada != null) {
                request.setAttribute("duplicadas", solicitacaoDAO.buscarDuplicadas(atualizada));
            }
        } catch (Exception e) {
            solicitacaoDAO.rollback();
            request.setAttribute("erro", e.getMessage());
            request.setAttribute("listaSolicitacoes", solicitacaoDAO.listarPorPerfil(atuacao));
            Solicitacao atual = solicitacaoDAO.find(id);
            request.setAttribute("solicitacaoSelecionada", atual);
            if (atual != null) {
                request.setAttribute("duplicadas", solicitacaoDAO.buscarDuplicadas(atual));
            }
        } finally {
            solicitacaoDAO.close();
        }

        request.getRequestDispatcher("/comissao.jsp").forward(request, response);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.sendRedirect("loginComissao");
    }
}
