package br.com.chamados.tecnico;

import br.com.chamados.tecnico.domain.ChamadoTecnico;
import br.com.chamados.tecnico.domain.TipoConexao;
import br.com.chamados.tecnico.messaging.Topicos;
import br.com.chamados.tecnico.repository.ChamadoTecnicoRepository;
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

import java.time.Duration;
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
@EmbeddedKafka(partitions = 1, topics = Topicos.CHAMADO_TECNICO)
class ChamadoTecnicoIntegrationTest {
    private static final String ATUALIZACAO_VALIDA = """
            {
              "tipoConexao": "FIBRA",
              "velocidadeContratada": 500,
              "velocidadeInformada": 50,
              "possuiSinal": true,
              "enderecoInstalacao": "Rua das Flores, 100 - Sao Paulo",
              "necessitaVisita": true
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EmbeddedKafkaBroker embeddedKafka;

    @Autowired
    private ChamadoTecnicoRepository repository;

    @Test
    void consomeAFilaEPersisteSomenteIdNomeEDescricao() throws Exception {
        publicar("101", mensagem(101, "Ana Souza", "Sem conexao desde ontem"));
        aguardarChamado(101L);

        ChamadoTecnico chamado = repository.findById(101L).orElseThrow();
        assertThat(chamado.getNomeCliente()).isEqualTo("Ana Souza");
        assertThat(chamado.getDescricao()).isEqualTo("Sem conexao desde ontem");
        assertThat(chamado.getTipoConexao()).isNull();
        assertThat(chamado.getVelocidadeContratada()).isNull();
        assertThat(chamado.getVelocidadeInformada()).isNull();
        assertThat(chamado.getPossuiSinal()).isNull();
        assertThat(chamado.getEnderecoInstalacao()).isNull();
        assertThat(chamado.getNecessitaVisita()).isNull();
    }

    @Test
    void mensagemDuplicadaNaoSobrescreveChamadoJaAtualizado() throws Exception {
        publicar("201", mensagem(201, "Bruno Lima", "Lentidao"));
        aguardarChamado(201L);

        mockMvc.perform(put("/api/chamados/tecnico/{id}", 201)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ATUALIZACAO_VALIDA))
                .andExpect(status().isOk());

        publicar("201", mensagem(201, "Nome Diferente", "Outra descricao"));
        publicar("202", mensagem(202, "Carla Dias", "Roteador reiniciando"));
        aguardarChamado(202L);

        ChamadoTecnico chamado = repository.findById(201L).orElseThrow();
        assertThat(chamado.getNomeCliente()).isEqualTo("Bruno Lima");
        assertThat(chamado.getDescricao()).isEqualTo("Lentidao");
        assertThat(chamado.getTipoConexao()).isEqualTo(TipoConexao.FIBRA);
    }

    @Test
    void mensagemInvalidaEDescartadaSemTravarOConsumidor() throws Exception {
        publicar("x", "isto nao e json");
        publicar("y", "{\"nomeCliente\":\"Sem Id\",\"descricao\":\"teste\"}");
        publicar("301", mensagem(301, "Diego Reis", "Instabilidade"));

        aguardarChamado(301L);
        assertThat(repository.findById(301L)).isPresent();
    }

    @Test
    void atualizaOsCamposTecnicosDoChamado() throws Exception {
        repository.save(new ChamadoTecnico(401L, "Elisa Costa", "Sem sinal"));

        mockMvc.perform(put("/api/chamados/tecnico/{id}", 401)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ATUALIZACAO_VALIDA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(401))
                .andExpect(jsonPath("$.nomeCliente").value("Elisa Costa"))
                .andExpect(jsonPath("$.descricao").value("Sem sinal"))
                .andExpect(jsonPath("$.tipoConexao").value("FIBRA"))
                .andExpect(jsonPath("$.velocidadeContratada").value(500))
                .andExpect(jsonPath("$.velocidadeInformada").value(50))
                .andExpect(jsonPath("$.possuiSinal").value(true))
                .andExpect(jsonPath("$.enderecoInstalacao").value("Rua das Flores, 100 - Sao Paulo"))
                .andExpect(jsonPath("$.necessitaVisita").value(true));
    }

    @Test
    void rejeitaAtualizacaoSemCamposObrigatorios() throws Exception {
        repository.save(new ChamadoTecnico(402L, "Fabio Nunes", "Queda de conexao"));

        mockMvc.perform(put("/api/chamados/tecnico/{id}", 402)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.tipoConexao").exists())
                .andExpect(jsonPath("$.campos.velocidadeContratada").exists())
                .andExpect(jsonPath("$.campos.velocidadeInformada").exists())
                .andExpect(jsonPath("$.campos.possuiSinal").exists())
                .andExpect(jsonPath("$.campos.enderecoInstalacao").exists())
                .andExpect(jsonPath("$.campos.necessitaVisita").exists());
    }

    @Test
    void rejeitaTipoDeConexaoInexistente() throws Exception {
        repository.save(new ChamadoTecnico(403L, "Gabi Melo", "Lentidao"));

        mockMvc.perform(put("/api/chamados/tecnico/{id}", 403)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ATUALIZACAO_VALIDA.replace("FIBRA", "SATELITE")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejeitaVelocidadeContratadaZero() throws Exception {
        repository.save(new ChamadoTecnico(404L, "Hugo Prado", "Lentidao"));

        mockMvc.perform(put("/api/chamados/tecnico/{id}", 404)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ATUALIZACAO_VALIDA.replace("\"velocidadeContratada\": 500", "\"velocidadeContratada\": 0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.velocidadeContratada").exists());
    }

    @Test
    void atualizarChamadoInexistenteRetorna404() throws Exception {
        mockMvc.perform(put("/api/chamados/tecnico/{id}", 999998)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ATUALIZACAO_VALIDA))
                .andExpect(status().isNotFound());
    }

    @Test
    void consultaPorIdELista() throws Exception {
        repository.save(new ChamadoTecnico(501L, "Iara Lopes", "Roteador com luz vermelha"));

        mockMvc.perform(get("/api/chamados/tecnico/{id}", 501))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(501))
                .andExpect(jsonPath("$.nomeCliente").value("Iara Lopes"))
                .andExpect(jsonPath("$.descricao").value("Roteador com luz vermelha"));

        mockMvc.perform(get("/api/chamados/tecnico"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == 501)]").exists());
    }

    @Test
    void consultarChamadoInexistenteRetorna404() throws Exception {
        mockMvc.perform(get("/api/chamados/tecnico/{id}", 999999))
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
            producer.send(new ProducerRecord<>(Topicos.CHAMADO_TECNICO, chave, valor)).get(10, TimeUnit.SECONDS);
        }
    }

    private void aguardarChamado(Long id) {
        await().atMost(Duration.ofSeconds(30))
                .pollInterval(Duration.ofMillis(200))
                .until(() -> repository.existsById(id));
    }
}
