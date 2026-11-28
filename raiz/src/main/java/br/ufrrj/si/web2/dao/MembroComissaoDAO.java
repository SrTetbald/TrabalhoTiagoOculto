package br.ufrrj.si.web2.dao;

import java.time.LocalDate;
import java.util.List;

import br.ufrrj.si.web2.model.AtuacaoComissao;
import br.ufrrj.si.web2.model.AtuacaoComissao.PerfilComissao;
import br.ufrrj.si.web2.model.MembroComissao;

public class MembroComissaoDAO extends DAO<MembroComissao> {

    public MembroComissaoDAO() {
        super();
    }

    public MembroComissao buscarPorUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return null;
        }
        List<MembroComissao> lista = findByField("username", username.trim());
        if (lista != null && !lista.isEmpty()) {
            return lista.get(0);
        }
        return null;
    }

    // Insere as contas pre-cadastradas da comissao caso a tabela ainda esteja vazia
    public void popularMembrosSeVazio() {
        List<MembroComissao> todos = findAll();
        if (todos != null && !todos.isEmpty()) {
            return;
        }

        begin();

        criarMembro("cmendes", "123456", "Prof. Carlos Mendes",
                PerfilComissao.COMISSAO_EXTENSAO, LocalDate.now().minusMonths(2), LocalDate.now().plusMonths(10));

        criarMembro("apatricia", "123456", "Profa. Ana Patrícia",
                PerfilComissao.COMISSAO_COMPLEMENTAR, LocalDate.now().minusMonths(2), LocalDate.now().plusMonths(10));

        criarMembro("rmarques", "123456", "Prof. Roberto Marques",
                PerfilComissao.COMISSAO_ESTAGIO, LocalDate.now().minusMonths(2), LocalDate.now().plusMonths(10));

        criarMembro("tfranca", "admin123", "Prof. Tiago França",
                PerfilComissao.COORDENADOR, LocalDate.now().minusYears(1), null);

        criarMembro("msecretaria", "123456", "Marcos Vinícius",
                PerfilComissao.SECRETARIO, LocalDate.now().minusYears(1), null);

        // Ex-membro com mandato vencido (para testar bloqueio de login)
        criarMembro("hsouza", "123456", "Profa. Helena Souza",
                PerfilComissao.COMISSAO_ESTAGIO, LocalDate.now().minusYears(2), LocalDate.now().minusDays(1));

        commit();
    }

    private void criarMembro(String username, String senha, String nome,
            PerfilComissao perfil, LocalDate inicio, LocalDate validade) {

        MembroComissao membro = new MembroComissao();
        membro.setUsername(username);
        membro.setSenha(senha);
        membro.setNomeCompleto(nome);

        AtuacaoComissao atuacao = new AtuacaoComissao();
        atuacao.setMembro(membro);
        atuacao.setPerfil(perfil);
        atuacao.setDataInicio(inicio);
        atuacao.setDataValidade(validade);
        atuacao.setAtivo(true);

        membro.getAtuacoes().add(atuacao);
        persist(membro);
    }
}
