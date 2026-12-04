package br.com.chamados.ticket.messaging;

public class FalhaPublicacaoException extends RuntimeException {
    public FalhaPublicacaoException(String topico, Throwable causa) {
        super("Nao foi possivel publicar o chamado na fila " + topico
                + ". O chamado nao foi registrado; tente novamente.", causa);
    }
}
