package br.ufrrj.si.web2.controller;

import java.io.IOException;
import java.util.List;

import br.ufrrj.si.web2.dao.DiscenteDAO;
import br.ufrrj.si.web2.dao.SolicitacaoDAO;
import br.ufrrj.si.web2.model.Discente;
import br.ufrrj.si.web2.model.Solicitacao;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/acessoDiscente")
public class AcessoDiscenteServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        String nome = request.getParameter("nomeCompleto");
        String matricula = request.getParameter("matricula");

        if (nome == null || nome.trim().isEmpty() || matricula == null || matricula.trim().isEmpty()) {
            request.setAttribute("erroLogin", "Informe o nome completo e a matrícula para acessar.");
            request.getRequestDispatcher("/index.jsp").forward(request, response);
            return;
        }

        DiscenteDAO discenteDAO = new DiscenteDAO();
        SolicitacaoDAO solicitacaoDAO = new SolicitacaoDAO();
        try {
            Discente discente = discenteDAO.buscarOuCriarDiscente(nome, matricula);
            List<Solicitacao> solicitacoes = solicitacaoDAO.listarPorDiscente(discente.getId());
            discente.setSolicitacoes(solicitacoes);

            HttpSession session = request.getSession(true);
            session.setAttribute("discenteLogado", discente);
        } finally {
            discenteDAO.close();
            solicitacaoDAO.close();
        }

        request.getRequestDispatcher("/discente.jsp").forward(request, response);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("discenteLogado") == null) {
            response.sendRedirect("index.jsp");
            return;
        }

        Discente discente = (Discente) session.getAttribute("discenteLogado");
        SolicitacaoDAO solicitacaoDAO = new SolicitacaoDAO();
        try {
            List<Solicitacao> solicitacoes = solicitacaoDAO.listarPorDiscente(discente.getId());
            discente.setSolicitacoes(solicitacoes);
            session.setAttribute("discenteLogado", discente);
        } finally {
            solicitacaoDAO.close();
        }

        request.getRequestDispatcher("/discente.jsp").forward(request, response);
    }
}
