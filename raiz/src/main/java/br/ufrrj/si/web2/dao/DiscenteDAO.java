package br.ufrrj.si.web2.dao;

import java.util.List;

import br.ufrrj.si.web2.model.Discente;

public class DiscenteDAO extends DAO<Discente> {

    public DiscenteDAO() {
        super();
    }

    public Discente buscarPorMatricula(String matricula) {
        if (matricula == null || matricula.trim().isEmpty()) {
            return null;
        }
        List<Discente> lista = findByField("matricula", matricula.trim());
        if (lista != null && !lista.isEmpty()) {
            return lista.get(0);
        }
        return null;
    }

    // Se a matricula ainda nao existe no banco, cria o discente automaticamente
    public Discente buscarOuCriarDiscente(String nome, String matricula) {
        Discente discente = buscarPorMatricula(matricula);
        if (discente != null) {
            return discente;
        }

        begin();
        Discente novo = new Discente();
        novo.setNomeCompleto(nome.trim());
        novo.setMatricula(matricula.trim());
        persist(novo);
        commit();

        return buscarPorMatricula(matricula);
    }
}
