package br.ufrrj.si.web2.model;

import java.io.Serializable;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "atuacoes_comissao")
public class AtuacaoComissao implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "membro_id", nullable = false)
    private MembroComissao membro;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PerfilComissao perfil;

    @Column(nullable = false)
    private LocalDate dataInicio;

    // Se null, significa mandato em aberto (indeterminado até encerramento)
    private LocalDate dataValidade;

    // Permite revogação manual imediata antes da dataValidade, se necessário
    @Column(nullable = false)
    private boolean ativo = true;

    public enum PerfilComissao {
        COMISSAO_EXTENSAO,
        COMISSAO_COMPLEMENTAR,
        COMISSAO_ESTAGIO,
        COORDENADOR,
        SECRETARIO
    }

    public AtuacaoComissao() {}

    // Verifica se o mandato está ativo e dentro do período de vigência
    public boolean isVigenteHoje() {
        if (!this.ativo) return false;
        LocalDate hoje = LocalDate.now();
        boolean iniciou = !hoje.isBefore(this.dataInicio);
        boolean naoExpirou = (this.dataValidade == null) || !hoje.isAfter(this.dataValidade);
        return iniciou && naoExpirou;
    }

    // Verifica se este perfil pode ver uma solicitação daquele tipo de horas
    public boolean podeVerTipoHoras(TipoHoras tipo) {
        if (perfil == PerfilComissao.COORDENADOR || perfil == PerfilComissao.SECRETARIO) {
            return true;
        }
        if (perfil == PerfilComissao.COMISSAO_EXTENSAO && tipo == TipoHoras.EXTENSAO) {
            return true;
        }
        if (perfil == PerfilComissao.COMISSAO_COMPLEMENTAR && tipo == TipoHoras.COMPLEMENTAR) {
            return true;
        }
        if (perfil == PerfilComissao.COMISSAO_ESTAGIO && tipo == TipoHoras.ESTAGIO) {
            return true;
        }
        return false;
    }

    // Getters e Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public MembroComissao getMembro() { return membro; }
    public void setMembro(MembroComissao membro) { this.membro = membro; }
    public PerfilComissao getPerfil() { return perfil; }
    public void setPerfil(PerfilComissao perfil) { this.perfil = perfil; }
    public LocalDate getDataInicio() { return dataInicio; }
    public void setDataInicio(LocalDate dataInicio) { this.dataInicio = dataInicio; }
    public LocalDate getDataValidade() { return dataValidade; }
    public void setDataValidade(LocalDate dataValidade) { this.dataValidade = dataValidade; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
}
