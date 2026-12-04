package br.com.chamados.financeiro.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "chamado_financeiro")
public class ChamadoFinanceiro {
    @Id
    private Long id;

    @Column(nullable = false)
    private String nomeCliente;

    @Column(nullable = false, length = 2000)
    private String descricao;

    @Column(length = 50)
    private String numeroFatura;

    @Column(precision = 12, scale = 2)
    private BigDecimal valorFatura;

    private LocalDate dataVencimento;

    private LocalDate dataPagamento;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private FormaPagamento formaPagamento;

    protected ChamadoFinanceiro() {
    }

    public ChamadoFinanceiro(Long id, String nomeCliente, String descricao) {
        this.id = id;
        this.nomeCliente = nomeCliente;
        this.descricao = descricao;
    }

    public void atualizar(String numeroFatura,
                          BigDecimal valorFatura,
                          LocalDate dataVencimento,
                          LocalDate dataPagamento,
                          FormaPagamento formaPagamento) {
        this.numeroFatura = numeroFatura;
        this.valorFatura = valorFatura;
        this.dataVencimento = dataVencimento;
        this.dataPagamento = dataPagamento;
        this.formaPagamento = formaPagamento;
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

    public String getNumeroFatura() {
        return numeroFatura;
    }

    public BigDecimal getValorFatura() {
        return valorFatura;
    }

    public LocalDate getDataVencimento() {
        return dataVencimento;
    }

    public LocalDate getDataPagamento() {
        return dataPagamento;
    }

    public FormaPagamento getFormaPagamento() {
        return formaPagamento;
    }
}
