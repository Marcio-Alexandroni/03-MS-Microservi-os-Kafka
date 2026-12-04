package br.com.chamados.ticket;

import br.com.chamados.ticket.messaging.FalhaPublicacaoException;
import br.com.chamados.ticket.messaging.PublicadorChamados;
import br.com.chamados.ticket.messaging.Topicos;
import br.com.chamados.ticket.repository.ChamadoRepository;
import br.com.chamados.ticket.repository.HistoricoChamadoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 1, topics = {Topicos.CHAMADO_TECNICO, Topicos.CHAMADO_FINANCEIRO})
class FalhaKafkaRollbackTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ChamadoRepository chamadoRepository;

    @Autowired
    private HistoricoChamadoRepository historicoRepository;

    @MockitoBean
    private PublicadorChamados publicador;

    @Test
    void quandoOKafkaFalhaRetorna503ENaoGravaNada() throws Exception {
        doThrow(new FalhaPublicacaoException(Topicos.CHAMADO_TECNICO, new RuntimeException("Kafka fora do ar")))
                .when(publicador).publicar(any(), any());

        String json = """
                {
                  "nomeCliente": "Cliente Rollback",
                  "email": "rollback@email.com",
                  "telefone": "11988887777",
                  "categoria": "TECNICO",
                  "descricao": "Sem conexao"
                }
                """;

        mockMvc.perform(post("/api/chamados").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));

        assertThat(chamadoRepository.count()).isZero();
        assertThat(historicoRepository.count()).isZero();
    }
}
