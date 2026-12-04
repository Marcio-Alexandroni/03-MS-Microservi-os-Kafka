package br.com.chamados.financeiro.messaging;

import br.com.chamados.financeiro.service.ChamadoFinanceiroService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class ChamadoFinanceiroListener {
    private static final Logger log = LoggerFactory.getLogger(ChamadoFinanceiroListener.class);

    private final ObjectMapper objectMapper;
    private final ChamadoFinanceiroService service;

    public ChamadoFinanceiroListener(ObjectMapper objectMapper, ChamadoFinanceiroService service) {
        this.objectMapper = objectMapper;
        this.service = service;
    }

    @KafkaListener(topics = Topicos.CHAMADO_FINANCEIRO, groupId = "financial-service")
    public void receber(String payload) {
        if (payload == null) {
            log.error("Mensagem vazia descartada da fila {}", Topicos.CHAMADO_FINANCEIRO);
            return;
        }

        ChamadoMensagem mensagem;
        try {
            mensagem = objectMapper.readValue(payload, ChamadoMensagem.class);
        } catch (JsonProcessingException e) {
            log.error("Mensagem com JSON invalido descartada da fila {}: {}", Topicos.CHAMADO_FINANCEIRO, payload);
            return;
        }

        if (mensagem == null || mensagem.id() == null || mensagem.nomeCliente() == null || mensagem.descricao() == null) {
            log.error("Mensagem sem id, nomeCliente ou descricao descartada da fila {}: {}",
                    Topicos.CHAMADO_FINANCEIRO, payload);
            return;
        }

        service.registrar(mensagem);
    }
}
