package br.ufrrj.si.web2.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import br.ufrrj.si.web2.dao.DiscenteDAO;
import br.ufrrj.si.web2.dao.MembroComissaoDAO;
import br.ufrrj.si.web2.dao.SolicitacaoDAO;
import br.ufrrj.si.web2.model.AtuacaoComissao;
import br.ufrrj.si.web2.model.AtuacaoComissao.PerfilComissao;
import br.ufrrj.si.web2.model.Discente;
import br.ufrrj.si.web2.model.HistoricoStatus;
import br.ufrrj.si.web2.model.MembroComissao;
import br.ufrrj.si.web2.model.Solicitacao;
import br.ufrrj.si.web2.model.StatusSolicitacao;
import br.ufrrj.si.web2.model.TipoHoras;

public class TesteDominioSGHA {

    public static void main(String[] args) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        System.out.println("=== TESTE DE DOMINIO E PERSISTENCIA (SGHA) ===\n");

        // 1. Teste das classes do modelo em memoria
        MembroComissao profCarlos = new MembroComissao();
        profCarlos.setNomeCompleto("Prof. Carlos Mendes");
        profCarlos.setUsername("cmendes");
        profCarlos.setSenha("123456");

        AtuacaoComissao atuacaoExtensao = new AtuacaoComissao();
        atuacaoExtensao.setMembro(profCarlos);
        atuacaoExtensao.setPerfil(PerfilComissao.COMISSAO_EXTENSAO);
        atuacaoExtensao.setDataInicio(LocalDate.now().minusMonths(2));
        atuacaoExtensao.setDataValidade(LocalDate.now().plusMonths(10));
        atuacaoExtensao.setAtivo(true);
        profCarlos.getAtuacoes().add(atuacaoExtensao);

        Discente aluno = new Discente();
        aluno.setNomeCompleto("Lucas Oliveira Santos");
        aluno.setMatricula("2024005412");

        Solicitacao sol = new Solicitacao();
        sol.setDiscente(aluno);
        sol.setTipoHoras(TipoHoras.EXTENSAO);
        sol.setNomeDocumento("certificado_feira_tecnologia_2026.pdf");
        sol.setCaminhoArquivoComprovante("/uploads/sgha/2024005412_feira.pdf");
        sol.setHorasSolicitadas(40);
        sol.setObservacaoDiscente("Atuei como monitor na Feira de Tecnologia.");

        sol.atualizarStatusPorDiscente(StatusSolicitacao.CRIADA, "Rascunho criado.");
        sol.atualizarStatusPorDiscente(StatusSolicitacao.ENVIADA, "Enviada para comissao.");
        sol.setHorasConcedidas(25);
        sol.setObservacaoParecerPublico("Deferido parcialmente (25h).");
        sol.atualizarStatusPorComissao(StatusSolicitacao.AVALIADA, "Parecer emitido.", profCarlos.getAtuacaoVigente());
        sol.atualizarStatusPorDiscente(StatusSolicitacao.ACEITA, "Discente aceitou o parecer.");

        System.out.println("Status final no teste de modelo: " + sol.getStatus());
        for (HistoricoStatus h : sol.getHistoricos()) {
            System.out.println("[" + h.getDataRegistro().format(fmt) + "] " + h.getStatus()
                    + " | " + h.getAlteradoPor() + " | " + h.getObservacaoOuParecer());
        }

        // 2. Teste de conexao e persistencia no MySQL usando os DAOs
        System.out.println("\n=== TESTE DE PERSISTENCIA NO MYSQL VIA DAO ===");
        MembroComissaoDAO membroDAO = new MembroComissaoDAO();
        DiscenteDAO discenteDAO = new DiscenteDAO();
        SolicitacaoDAO solicitacaoDAO = new SolicitacaoDAO();

        try {
            membroDAO.popularMembrosSeVazio();
            List<MembroComissao> membros = membroDAO.findAll();
            System.out.println("Membros da comissao no banco: " + membros.size());

            Discente d = discenteDAO.buscarOuCriarDiscente("Carlos Eduardo da Silva", "2023019823");
            List<Solicitacao> lista = solicitacaoDAO.listarPorDiscente(d.getId());
            System.out.println("Discente no banco: " + d.getNomeCompleto() + " | Solicitacoes: " + lista.size());
        } finally {
            membroDAO.close();
            discenteDAO.close();
            solicitacaoDAO.close();
        }
    }
}
