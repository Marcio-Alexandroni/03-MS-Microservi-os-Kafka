package br.com.chamados.ticket.messaging;

import br.com.chamados.ticket.domain.Categoria;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.common.KafkaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PublicadorChamadosTest {
    private static final String JSON_ESPERADO = "{\"id\":7,\"nomeCliente\":\"Ana\",\"descricao\":\"Sem internet\"}";

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    private PublicadorChamados publicador;

    @BeforeEach
    void setUp() {
        publicador = new PublicadorChamados(kafkaTemplate, new ObjectMapper());
    }

    @Test
    void publicaJsonComIdNomeEDescricaoNaFilaTecnicaUsandoOIdComoChave() {
        when(kafkaTemplate.send("chamado-tecnico", "7", JSON_ESPERADO))
                .thenReturn(CompletableFuture.completedFuture(null));

        publicador.publicar(Categoria.TECNICO, new ChamadoMensagem(7L, "Ana", "Sem internet"));

        verify(kafkaTemplate).send("chamado-tecnico", "7", JSON_ESPERADO);
    }

    @Test
    void publicaNaFilaFinanceira() {
        when(kafkaTemplate.send("chamado-financeiro", "7", JSON_ESPERADO))
                .thenReturn(CompletableFuture.completedFuture(null));

        publicador.publicar(Categoria.FINANCEIRO, new ChamadoMensagem(7L, "Ana", "Sem internet"));

        verify(kafkaTemplate).send("chamado-financeiro", "7", JSON_ESPERADO);
    }

    @Test
    void lancaExcecaoQuandoOKafkaRecusaAMensagem() {
        when(kafkaTemplate.send("chamado-tecnico", "7", JSON_ESPERADO))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("broker recusou")));

        assertThatThrownBy(() -> publicador.publicar(Categoria.TECNICO, new ChamadoMensagem(7L, "Ana", "Sem internet")))
                .isInstanceOf(FalhaPublicacaoException.class);
    }

    @Test
    void lancaExcecaoQuandoOKafkaEstaInacessivel() {
        when(kafkaTemplate.send("chamado-tecnico", "7", JSON_ESPERADO))
                .thenThrow(new KafkaException("broker indisponivel"));

        assertThatThrownBy(() -> publicador.publicar(Categoria.TECNICO, new ChamadoMensagem(7L, "Ana", "Sem internet")))
                .isInstanceOf(FalhaPublicacaoException.class);
    }
}
