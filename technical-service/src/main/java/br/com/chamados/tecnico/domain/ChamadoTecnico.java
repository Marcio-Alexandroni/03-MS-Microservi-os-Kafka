package br.com.chamados.tecnico.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "chamado_tecnico")
public class ChamadoTecnico {
    @Id
    private Long id;

    @Column(nullable = false)
    private String nomeCliente;

    @Column(nullable = false, length = 2000)
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private TipoConexao tipoConexao;

    private Integer velocidadeContratada;

    private Integer velocidadeInformada;

    private Boolean possuiSinal;

    @Column(length = 500)
    private String enderecoInstalacao;

    private Boolean necessitaVisita;

    protected ChamadoTecnico() {
    }

    public ChamadoTecnico(Long id, String nomeCliente, String descricao) {
        this.id = id;
        this.nomeCliente = nomeCliente;
        this.descricao = descricao;
    }

    public void atualizar(TipoConexao tipoConexao,
                          Integer velocidadeContratada,
                          Integer velocidadeInformada,
                          Boolean possuiSinal,
                          String enderecoInstalacao,
                          Boolean necessitaVisita) {
        this.tipoConexao = tipoConexao;
        this.velocidadeContratada = velocidadeContratada;
        this.velocidadeInformada = velocidadeInformada;
        this.possuiSinal = possuiSinal;
        this.enderecoInstalacao = enderecoInstalacao;
        this.necessitaVisita = necessitaVisita;
    }

    public Long getId() {
        return id;
    }

    public String getNomeCliente() {
        return nomeCliente;
    }

    public String getDescricao() {
        return descricao;
    }

    public TipoConexao getTipoConexao() {
        return tipoConexao;
    }

    public Integer getVelocidadeContratada() {
        return velocidadeContratada;
    }

    public Integer getVelocidadeInformada() {
        return velocidadeInformada;
    }

    public Boolean getPossuiSinal() {
        return possuiSinal;
    }

    public String getEnderecoInstalacao() {
        return enderecoInstalacao;
    }

    public Boolean getNecessitaVisita() {
        return necessitaVisita;
    }
}
