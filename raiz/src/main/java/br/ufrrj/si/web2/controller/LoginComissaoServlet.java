package br.ufrrj.si.web2.controller;

import java.io.IOException;
import java.util.List;

import br.ufrrj.si.web2.dao.MembroComissaoDAO;
import br.ufrrj.si.web2.dao.SolicitacaoDAO;
import br.ufrrj.si.web2.model.AtuacaoComissao;
import br.ufrrj.si.web2.model.MembroComissao;
import br.ufrrj.si.web2.model.Solicitacao;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/loginComissao")
public class LoginComissaoServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        String username = request.getParameter("username");
        String senha = request.getParameter("senha");

        MembroComissaoDAO membroDAO = new MembroComissaoDAO();
        try {
            membroDAO.popularMembrosSeVazio();
            MembroComissao membro = membroDAO.buscarPorUsername(username);

            if (membro == null || !membro.getSenha().equals(senha)) {
                request.setAttribute("erroLogin", "Usuário ou senha incorretos.");
                request.getRequestDispatcher("/index.jsp").forward(request, response);
                return;
            }

            AtuacaoComissao atuacao = membro.getAtuacaoVigente();
            if (atuacao == null) {
                request.setAttribute("erroLogin", "Mandato expirado ou inativo para " + membro.getNomeCompleto());
                request.getRequestDispatcher("/index.jsp").forward(request, response);
                return;
            }

            HttpSession session = request.getSession(true);
            session.setAttribute("membroLogado", membro);
            session.setAttribute("atuacaoVigente", atuacao);
        } finally {
            membroDAO.close();
        }

        carregarTelaComissao(request, response);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("atuacaoVigente") == null) {
            response.sendRedirect("index.jsp");
            return;
        }
        carregarTelaComissao(request, response);
    }

    private void carregarTelaComissao(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        AtuacaoComissao atuacao = (AtuacaoComissao) session.getAttribute("atuacaoVigente");

        String buscaDiscente = request.getParameter("buscaDiscente");

        SolicitacaoDAO solicitacaoDAO = new SolicitacaoDAO();
        try {
            List<Solicitacao> lista = solicitacaoDAO.listarPorPerfil(atuacao, buscaDiscente);
            request.setAttribute("listaSolicitacoes", lista);
            request.setAttribute("buscaDiscente", buscaDiscente);

            Solicitacao selecionada = null;
            String idParam = request.getParameter("id");
            if (idParam != null && !idParam.isEmpty()) {
                Long idBuscado = Long.valueOf(idParam);
                // Garante que a solicitacao selecionada respeita as mesmas regras de visibilidade do perfil
                for (Solicitacao s : lista) {
                    if (s.getId().equals(idBuscado)) {
                        selecionada = s;
                        break;
                    }
                }
            }
            if (selecionada == null && !lista.isEmpty()) {
                selecionada = lista.get(0);
            }

            request.setAttribute("solicitacaoSelecionada", selecionada);
            if (selecionada != null) {
                request.setAttribute("duplicadas", solicitacaoDAO.buscarDuplicadas(selecionada));
            }
        } finally {
            solicitacaoDAO.close();
        }

        request.getRequestDispatcher("/comissao.jsp").forward(request, response);
    }
}
