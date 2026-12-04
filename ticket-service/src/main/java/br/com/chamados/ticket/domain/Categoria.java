package br.com.chamados.ticket.domain;

import br.com.chamados.ticket.messaging.Topicos;

public enum Categoria {
    TECNICO(Topicos.CHAMADO_TECNICO),
    FINANCEIRO(Topicos.CHAMADO_FINANCEIRO);

    private final String topico;

    Categoria(String topico) {
        this.topico = topico;
    }

    public String getTopico() {
        return topico;
    }
}
