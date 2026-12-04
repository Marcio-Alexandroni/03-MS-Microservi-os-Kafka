package br.com.chamados.ticket.messaging;

import br.com.chamados.ticket.domain.Categoria;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class PublicadorChamados {
    private static final Logger log = LoggerFactory.getLogger(PublicadorChamados.class);
    private static final long TIMEOUT_SEGUNDOS = 10;

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public PublicadorChamados(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void publicar(Categoria categoria, ChamadoMensagem mensagem) {
        String topico = categoria.getTopico();
        String chave = String.valueOf(mensagem.id());

        String json;
        try {
            json = objectMapper.writeValueAsString(mensagem);
        } catch (JsonProcessingException e) {
            throw new FalhaPublicacaoException(topico, e);
        }

        try {
            kafkaTemplate.send(topico, chave, json).get(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FalhaPublicacaoException(topico, e);
        } catch (Exception e) {
            throw new FalhaPublicacaoException(topico, e);
        }
        log.info("Chamado {} publicado na fila {}", chave, topico);
    }
}
