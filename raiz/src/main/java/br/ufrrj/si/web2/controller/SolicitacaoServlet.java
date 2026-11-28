package br.ufrrj.si.web2.controller;

import java.io.File;
import java.io.IOException;
import java.util.List;

import br.ufrrj.si.web2.dao.DiscenteDAO;
import br.ufrrj.si.web2.dao.SolicitacaoDAO;
import br.ufrrj.si.web2.model.Discente;
import br.ufrrj.si.web2.model.Solicitacao;
import br.ufrrj.si.web2.model.StatusSolicitacao;
import br.ufrrj.si.web2.model.TipoHoras;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;

@WebServlet("/solicitacao")
@MultipartConfig(
    fileSizeThreshold = 1024 * 1024 * 1, // 1 MB
    maxFileSize = 1024 * 1024 * 5,       // 5 MB
    maxRequestSize = 1024 * 1024 * 10    // 10 MB
)
public class SolicitacaoServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("discenteLogado") == null) {
            response.sendRedirect("index.jsp");
            return;
        }

        Discente discenteSessao = (Discente) session.getAttribute("discenteLogado");
        String acao = request.getParameter("acao");

        DiscenteDAO discenteDAO = new DiscenteDAO();
        SolicitacaoDAO solicitacaoDAO = new SolicitacaoDAO();

        try {
            // 1. Cadastrar nova solicitacao com upload de comprovante
            if ("salvar_rascunho".equals(acao) || "enviar_comissao".equals(acao)) {
                TipoHoras tipo = TipoHoras.valueOf(request.getParameter("tipoHoras"));
                String nomeDoc = request.getParameter("nomeDocumento");
                Integer horas = Integer.valueOf(request.getParameter("horasSolicitadas"));
                String obs = request.getParameter("observacaoDiscente");

                Part filePart = request.getPart("arquivoComprovante");
                String caminhoSalvo = "";

                if (filePart != null && filePart.getSize() > 0) {
                    File pastaUploads = new File("/uploads/sgha");
                    if (!pastaUploads.exists() && !pastaUploads.mkdirs()) {
                        pastaUploads = new File(System.getProperty("user.home"), "uploads/sgha");
                        pastaUploads.mkdirs();
                    }
                    String nomeOriginal = new File(filePart.getSubmittedFileName()).getName();
                    String nomeUnico = discenteSessao.getMatricula() + "_" + System.currentTimeMillis() + "_" + nomeOriginal;
                    File destino = new File(pastaUploads, nomeUnico);
                    filePart.write(destino.getAbsolutePath());
                    caminhoSalvo = destino.getAbsolutePath();
                }

                Discente discente = discenteDAO.find(discenteSessao.getId());

                solicitacaoDAO.begin();
                Solicitacao nova = new Solicitacao();
                nova.setDiscente(discente);
                nova.setTipoHoras(tipo);
                nova.setNomeDocumento(nomeDoc);
                nova.setCaminhoArquivoComprovante(caminhoSalvo);
                nova.setHorasSolicitadas(horas);
                nova.setObservacaoDiscente(obs);

                nova.atualizarStatusPorDiscente(StatusSolicitacao.CRIADA, "Criada pelo discente.");
                if ("enviar_comissao".equals(acao)) {
                    nova.atualizarStatusPorDiscente(StatusSolicitacao.ENVIADA, "Enviada para a comissão.");
                }

                solicitacaoDAO.merge(nova);
                solicitacaoDAO.commit();

                request.setAttribute("msg", "Solicitação cadastrada! Arquivo salvo em: " + caminhoSalvo);
            } else {
                // 2. Mudanca de status ou exclusao de solicitacao existente
                Long idSolicitacao = Long.valueOf(request.getParameter("idSolicitacao"));
                Solicitacao s = solicitacaoDAO.find(idSolicitacao);

                if (s == null || !s.getDiscente().getId().equals(discenteSessao.getId())) {
                    throw new IllegalStateException("Solicitação não encontrada.");
                }

                if ("excluir".equals(acao)) {
                    if (s.getStatus() != StatusSolicitacao.CRIADA) {
                        throw new IllegalStateException("Só é possível excluir solicitações com status CRIADA.");
                    }
                    solicitacaoDAO.begin();
                    solicitacaoDAO.remove(s);
                    solicitacaoDAO.commit();
                    request.setAttribute("msg", "Solicitação #" + idSolicitacao + " excluída.");
                } else if ("enviar".equals(acao)) {
                    solicitacaoDAO.begin();
                    s.atualizarStatusPorDiscente(StatusSolicitacao.ENVIADA, "Enviada para a comissão.");
                    solicitacaoDAO.merge(s);
                    solicitacaoDAO.commit();
                    request.setAttribute("msg", "Solicitação #" + idSolicitacao + " enviada.");
                } else if ("cancelar".equals(acao)) {
                    solicitacaoDAO.begin();
                    s.atualizarStatusPorDiscente(StatusSolicitacao.CANCELADA, "Cancelada pelo discente.");
                    solicitacaoDAO.merge(s);
                    solicitacaoDAO.commit();
                    request.setAttribute("msg", "Solicitação #" + idSolicitacao + " cancelada.");
                } else if ("aceitar".equals(acao)) {
                    solicitacaoDAO.begin();
                    s.atualizarStatusPorDiscente(StatusSolicitacao.ACEITA, "Parecer aceito pelo discente.");
                    solicitacaoDAO.merge(s);
                    solicitacaoDAO.commit();
                    request.setAttribute("msg", "Parecer aceito! Solicitação #" + idSolicitacao + " concluída.");
                } else if ("recurso".equals(acao)) {
                    solicitacaoDAO.begin();
                    s.atualizarStatusPorDiscente(StatusSolicitacao.RECURSO, "Recurso aberto pelo discente.");
                    solicitacaoDAO.merge(s);
                    solicitacaoDAO.commit();
                    request.setAttribute("msg", "Recurso aberto para a solicitação #" + idSolicitacao + ".");
                } else if ("recurso_colegiado".equals(acao)) {
                    solicitacaoDAO.begin();
                    s.atualizarStatusPorDiscente(StatusSolicitacao.RECURSO_COLEGIADO, "Recurso ao Colegiado aberto.");
                    solicitacaoDAO.merge(s);
                    solicitacaoDAO.commit();
                    request.setAttribute("msg", "Recurso Colegiado aberto para a solicitação #" + idSolicitacao + ".");
                }
            }

            // Atualiza a lista na sessao para mostrar na tabela da JSP
            List<Solicitacao> listaAtualizada = solicitacaoDAO.listarPorDiscente(discenteSessao.getId());
            discenteSessao.setSolicitacoes(listaAtualizada);
            session.setAttribute("discenteLogado", discenteSessao);

        } catch (Exception e) {
            solicitacaoDAO.rollback();
            request.setAttribute("erro", e.getMessage());
        } finally {
            discenteDAO.close();
            solicitacaoDAO.close();
        }

        request.getRequestDispatcher("/discente.jsp").forward(request, response);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.sendRedirect("acessoDiscente");
    }
}
