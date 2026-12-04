package br.com.chamados.financeiro;

import br.com.chamados.financeiro.domain.ChamadoFinanceiro;
import br.com.chamados.financeiro.domain.FormaPagamento;
import br.com.chamados.financeiro.messaging.Topicos;
import br.com.chamados.financeiro.repository.ChamadoFinanceiroRepository;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 1, topics = Topicos.CHAMADO_FINANCEIRO)
class ChamadoFinanceiroIntegrationTest {
    private static final String ATUALIZACAO_VALIDA = """
            {
              "numeroFatura": "FAT-2026-0001",
              "valorFatura": 149.90,
              "dataVencimento": "2026-12-10",
              "dataPagamento": "2026-12-08",
              "formaPagamento": "PIX"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EmbeddedKafkaBroker embeddedKafka;

    @Autowired
    private ChamadoFinanceiroRepository repository;

    @Test
    void consomeAFilaEPersisteSomenteIdNomeEDescricao() throws Exception {
        publicar("101", mensagem(101, "Ana Souza", "Fatura em aberto"));
        aguardarChamado(101L);

        ChamadoFinanceiro chamado = repository.findById(101L).orElseThrow();
        assertThat(chamado.getNomeCliente()).isEqualTo("Ana Souza");
        assertThat(chamado.getDescricao()).isEqualTo("Fatura em aberto");
        assertThat(chamado.getNumeroFatura()).isNull();
        assertThat(chamado.getValorFatura()).isNull();
        assertThat(chamado.getDataVencimento()).isNull();
        assertThat(chamado.getDataPagamento()).isNull();
        assertThat(chamado.getFormaPagamento()).isNull();
    }

    @Test
    void mensagemDuplicadaNaoSobrescreveChamadoJaAtualizado() throws Exception {
        publicar("201", mensagem(201, "Bruno Lima", "Pagamento nao reconhecido"));
        aguardarChamado(201L);

        mockMvc.perform(put("/api/chamados/financeiro/{id}", 201)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ATUALIZACAO_VALIDA))
                .andExpect(status().isOk());

        publicar("201", mensagem(201, "Nome Diferente", "Outra descricao"));
        publicar("202", mensagem(202, "Carla Dias", "Segunda via"));
        aguardarChamado(202L);

        ChamadoFinanceiro chamado = repository.findById(201L).orElseThrow();
        assertThat(chamado.getNomeCliente()).isEqualTo("Bruno Lima");
        assertThat(chamado.getDescricao()).isEqualTo("Pagamento nao reconhecido");
        assertThat(chamado.getNumeroFatura()).isEqualTo("FAT-2026-0001");
    }

    @Test
    void mensagemInvalidaEDescartadaSemTravarOConsumidor() throws Exception {
        publicar("x", "isto nao e json");
        publicar("y", "{\"nomeCliente\":\"Sem Id\",\"descricao\":\"teste\"}");
        publicar("301", mensagem(301, "Diego Reis", "Contestacao de cobranca"));

        aguardarChamado(301L);
        assertThat(repository.findById(301L)).isPresent();
    }

    @Test
    void atualizaOsDadosDaFatura() throws Exception {
        repository.save(new ChamadoFinanceiro(401L, "Elisa Costa", "Segunda via de fatura"));

        mockMvc.perform(put("/api/chamados/financeiro/{id}", 401)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ATUALIZACAO_VALIDA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(401))
                .andExpect(jsonPath("$.nomeCliente").value("Elisa Costa"))
                .andExpect(jsonPath("$.descricao").value("Segunda via de fatura"))
                .andExpect(jsonPath("$.numeroFatura").value("FAT-2026-0001"))
                .andExpect(jsonPath("$.valorFatura").isNumber())
                .andExpect(jsonPath("$.dataVencimento").value("2026-12-10"))
                .andExpect(jsonPath("$.dataPagamento").value("2026-12-08"))
                .andExpect(jsonPath("$.formaPagamento").value("PIX"));

        ChamadoFinanceiro salvo = repository.findById(401L).orElseThrow();
        assertThat(salvo.getValorFatura()).isEqualByComparingTo(new BigDecimal("149.90"));
        assertThat(salvo.getDataVencimento()).isEqualTo(LocalDate.of(2026, 12, 10));
        assertThat(salvo.getFormaPagamento()).isEqualTo(FormaPagamento.PIX);
    }

    @Test
    void aceitaFaturaEmAbertoSemDataEFormaDePagamento() throws Exception {
        repository.save(new ChamadoFinanceiro(402L, "Fabio Nunes", "Fatura em aberto"));

        String faturaEmAberto = """
                {
                  "numeroFatura": "FAT-2026-0002",
                  "valorFatura": 99.90,
                  "dataVencimento": "2026-12-15"
                }
                """;

        mockMvc.perform(put("/api/chamados/financeiro/{id}", 402)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(faturaEmAberto))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroFatura").value("FAT-2026-0002"))
                .andExpect(jsonPath("$.dataPagamento").doesNotExist())
                .andExpect(jsonPath("$.formaPagamento").doesNotExist());
    }

    @Test
    void rejeitaAtualizacaoSemCamposObrigatorios() throws Exception {
        repository.save(new ChamadoFinanceiro(403L, "Gabi Melo", "Cobranca indevida"));

        mockMvc.perform(put("/api/chamados/financeiro/{id}", 403)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.numeroFatura").exists())
                .andExpect(jsonPath("$.campos.valorFatura").exists())
                .andExpect(jsonPath("$.campos.dataVencimento").exists());
    }

    @Test
    void rejeitaFormaDePagamentoInexistente() throws Exception {
        repository.save(new ChamadoFinanceiro(404L, "Hugo Prado", "Pagamento nao reconhecido"));

        mockMvc.perform(put("/api/chamados/financeiro/{id}", 404)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ATUALIZACAO_VALIDA.replace("PIX", "DINHEIRO")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejeitaValorNegativo() throws Exception {
        repository.save(new ChamadoFinanceiro(405L, "Iara Lopes", "Contestacao"));

        mockMvc.perform(put("/api/chamados/financeiro/{id}", 405)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ATUALIZACAO_VALIDA.replace("149.90", "-10.00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.valorFatura").exists());
    }

    @Test
    void atualizarChamadoInexistenteRetorna404() throws Exception {
        mockMvc.perform(put("/api/chamados/financeiro/{id}", 999998)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ATUALIZACAO_VALIDA))
                .andExpect(status().isNotFound());
    }

    @Test
    void consultaPorIdELista() throws Exception {
        repository.save(new ChamadoFinanceiro(501L, "Joana Reis", "Reimpressao de fatura"));

        mockMvc.perform(get("/api/chamados/financeiro/{id}", 501))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(501))
                .andExpect(jsonPath("$.nomeCliente").value("Joana Reis"))
                .andExpect(jsonPath("$.descricao").value("Reimpressao de fatura"));

        mockMvc.perform(get("/api/chamados/financeiro"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == 501)]").exists());
    }

    @Test
    void consultarChamadoInexistenteRetorna404() throws Exception {
        mockMvc.perform(get("/api/chamados/financeiro/{id}", 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    private String mensagem(long id, String nome, String descricao) {
        return "{\"id\":%d,\"nomeCliente\":\"%s\",\"descricao\":\"%s\"}".formatted(id, nome, descricao);
    }

    private void publicar(String chave, String valor) throws Exception {
        Map<String, Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, embeddedKafka.getBrokersAsString());
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        try (KafkaProducer<String, String> producer = new KafkaProducer<>(props)) {
            producer.send(new ProducerRecord<>(Topicos.CHAMADO_FINANCEIRO, chave, valor)).get(10, TimeUnit.SECONDS);
        }
    }

    private void aguardarChamado(Long id) {
        await().atMost(Duration.ofSeconds(30))
                .pollInterval(Duration.ofMillis(200))
                .until(() -> repository.existsById(id));
    }
}
