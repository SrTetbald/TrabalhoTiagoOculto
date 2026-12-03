package br.ufrrj.si.web2.dao;

import java.util.ArrayList;
import java.util.List;

import br.ufrrj.si.web2.model.AtuacaoComissao;
import br.ufrrj.si.web2.model.AtuacaoComissao.PerfilComissao;
import br.ufrrj.si.web2.model.Solicitacao;
import br.ufrrj.si.web2.model.StatusSolicitacao;
import jakarta.persistence.Query;

public class SolicitacaoDAO extends DAO<Solicitacao> {

    public SolicitacaoDAO() {
        super();
    }

    @SuppressWarnings("unchecked")
    public List<Solicitacao> listarPorDiscente(Long discenteId) {
        Query q = getManager().createQuery(
                "select s from Solicitacao s where s.discente.id = :id order by s.id");
        q.setParameter("id", discenteId);
        return (List<Solicitacao>) q.getResultList();
    }

    // Retorna apenas as solicitacoes que o perfil logado tem permissao para ver
    public List<Solicitacao> listarPorPerfil(AtuacaoComissao atuacao) {
        return listarPorPerfil(atuacao, null);
    }

    // Filtra por perfil e opcionalmente por nome ou matricula do discente (usado na consulta do Secretario/Comissoes)
    public List<Solicitacao> listarPorPerfil(AtuacaoComissao atuacao, String buscaDiscente) {
        List<Solicitacao> resultado = new ArrayList<>();
        List<Solicitacao> todas = findAll();
        String termo = (buscaDiscente != null) ? buscaDiscente.trim().toLowerCase() : "";

        for (Solicitacao s : todas) {
            // Rascunho (CRIADA) so o proprio aluno pode ver
            if (s.getStatus() == StatusSolicitacao.CRIADA) {
                continue;
            }
            // Cancelada nao aparece para as comissoes comuns (so Coordenador e Secretario)
            if (s.getStatus() == StatusSolicitacao.CANCELADA
                    && atuacao.getPerfil() != PerfilComissao.COORDENADOR
                    && atuacao.getPerfil() != PerfilComissao.SECRETARIO) {
                continue;
            }
            if (!atuacao.podeVerTipoHoras(s.getTipoHoras())) {
                continue;
            }
            if (!termo.isEmpty()) {
                String nome = s.getDiscente().getNomeCompleto() != null
                        ? s.getDiscente().getNomeCompleto().toLowerCase() : "";
                String mat = s.getDiscente().getMatricula() != null
                        ? s.getDiscente().getMatricula().toLowerCase() : "";
                if (!nome.contains(termo) && !mat.contains(termo)) {
                    continue;
                }
            }
            resultado.add(s);
        }
        return resultado;
    }

    // Verifica se o mesmo discente ja enviou outro documento com nome igual ou parecido
    public List<Solicitacao> buscarDuplicadas(Solicitacao atual) {
        List<Solicitacao> duplicadas = new ArrayList<>();
        if (atual == null || atual.getDiscente() == null || atual.getNomeDocumento() == null) {
            return duplicadas;
        }

        String nomeAtual = atual.getNomeDocumento().trim().toLowerCase();
        if (nomeAtual.isEmpty()) {
            return duplicadas;
        }
        List<Solicitacao> doAluno = listarPorDiscente(atual.getDiscente().getId());

        for (Solicitacao outra : doAluno) {
            if (!outra.getId().equals(atual.getId()) && outra.getStatus() != StatusSolicitacao.CRIADA
                    && outra.getNomeDocumento() != null) {
                String nomeOutra = outra.getNomeDocumento().trim().toLowerCase();
                if (!nomeOutra.isEmpty()
                        && (nomeAtual.equals(nomeOutra) || nomeAtual.contains(nomeOutra) || nomeOutra.contains(nomeAtual))) {
                    duplicadas.add(outra);
                }
            }
        }
        return duplicadas;
    }
}
