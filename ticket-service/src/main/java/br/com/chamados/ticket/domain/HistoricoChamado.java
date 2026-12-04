package br.com.chamados.ticket.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "historico_chamado")
public class HistoricoChamado {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long chamadoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusChamado status;

    @Column(nullable = false, length = 500)
    private String evento;

    @Column(nullable = false)
    private LocalDateTime dataHora;

    protected HistoricoChamado() {
    }

    public HistoricoChamado(Long chamadoId, StatusChamado status, String evento) {
        this.chamadoId = chamadoId;
        this.status = status;
        this.evento = evento;
        this.dataHora = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Long getChamadoId() {
        return chamadoId;
    }

    public StatusChamado getStatus() {
        return status;
    }

    public String getEvento() {
        return evento;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }
}
