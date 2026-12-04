package br.com.chamados.ticket;

import br.com.chamados.ticket.messaging.Topicos;
import com.jayway.jsonpath.JsonPath;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 1, topics = {Topicos.CHAMADO_TECNICO, Topicos.CHAMADO_FINANCEIRO})
class ChamadoIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EmbeddedKafkaBroker embeddedKafka;

    @Test
    void abreChamadoComTodosOsCamposStatusAbertoEDataDeAbertura() throws Exception {
        mockMvc.perform(post("/api/chamados")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo("TECNICO", "Maria Silva")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nomeCliente").value("Maria Silva"))
                .andExpect(jsonPath("$.email").value("cliente@email.com"))
                .andExpect(jsonPath("$.telefone").value("11999990000"))
                .andExpect(jsonPath("$.categoria").value("TECNICO"))
                .andExpect(jsonPath("$.descricao").value("Descricao do problema"))
                .andExpect(jsonPath("$.status").value("ABERTO"))
                .andExpect(jsonPath("$.dataAbertura").exists());
    }

    @Test
    void roteiaCadaCategoriaParaASuaFilaComSomenteIdNomeEDescricao() throws Exception {
        long idTecnico = abrir("TECNICO", "Cliente Tecnico");
        long idFinanceiro = abrir("FINANCEIRO", "Cliente Financeiro");

        List<ConsumerRecord<String, String>> filaTecnica =
                lerAteEncontrar(Topicos.CHAMADO_TECNICO, String.valueOf(idTecnico));
        List<ConsumerRecord<String, String>> filaFinanceira =
                lerAteEncontrar(Topicos.CHAMADO_FINANCEIRO, String.valueOf(idFinanceiro));

        List<String> chavesTecnicas = filaTecnica.stream().map(ConsumerRecord::key).toList();
        List<String> chavesFinanceiras = filaFinanceira.stream().map(ConsumerRecord::key).toList();
        assertThat(chavesTecnicas).doesNotContain(String.valueOf(idFinanceiro));
        assertThat(chavesFinanceiras).doesNotContain(String.valueOf(idTecnico));

        Map<String, Object> mensagemTecnica = payload(filaTecnica, idTecnico);
        assertThat(mensagemTecnica).containsOnlyKeys("id", "nomeCliente", "descricao");
        assertThat(((Number) mensagemTecnica.get("id")).longValue()).isEqualTo(idTecnico);
        assertThat(mensagemTecnica.get("nomeCliente")).isEqualTo("Cliente Tecnico");
        assertThat(mensagemTecnica.get("descricao")).isEqualTo("Descricao do problema");

        Map<String, Object> mensagemFinanceira = payload(filaFinanceira, idFinanceiro);
        assertThat(mensagemFinanceira).containsOnlyKeys("id", "nomeCliente", "descricao");
        assertThat(((Number) mensagemFinanceira.get("id")).longValue()).isEqualTo(idFinanceiro);
        assertThat(mensagemFinanceira.get("nomeCliente")).isEqualTo("Cliente Financeiro");
    }

    @Test
    void rejeitaChamadoSemCamposObrigatorios() throws Exception {
        mockMvc.perform(post("/api/chamados").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.campos.nomeCliente").exists())
                .andExpect(jsonPath("$.campos.email").exists())
                .andExpect(jsonPath("$.campos.telefone").exists())
                .andExpect(jsonPath("$.campos.categoria").exists())
                .andExpect(jsonPath("$.campos.descricao").exists());
    }

    @Test
    void rejeitaEmailInvalido() throws Exception {
        String json = corpo("TECNICO", "Maria").replace("cliente@email.com", "email-sem-arroba");
        mockMvc.perform(post("/api/chamados").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.email").exists());
    }

    @Test
    void rejeitaCategoriaInexistente() throws Exception {
        mockMvc.perform(post("/api/chamados")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo("SUPORTE", "Maria")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void consultaChamadoPorIdEListaChamados() throws Exception {
        long id = abrir("FINANCEIRO", "Joao Pereira");

        mockMvc.perform(get("/api/chamados/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(Math.toIntExact(id)))
                .andExpect(jsonPath("$.nomeCliente").value("Joao Pereira"))
                .andExpect(jsonPath("$.categoria").value("FINANCEIRO"));

        mockMvc.perform(get("/api/chamados"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)]", id).exists());
    }

    @Test
    void retorna404ParaChamadoInexistente() throws Exception {
        mockMvc.perform(get("/api/chamados/{id}", 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        mockMvc.perform(get("/api/chamados/{id}/historico", 999999))
                .andExpect(status().isNotFound());
    }

    @Test
    void retorna400ParaIdNaoNumerico() throws Exception {
        mockMvc.perform(get("/api/chamados/abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registraHistoricoDeAberturaEEncaminhamento() throws Exception {
        long id = abrir("TECNICO", "Paula Rocha");

        mockMvc.perform(get("/api/chamados/{id}/historico", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].status").value("ABERTO"))
                .andExpect(jsonPath("$[0].evento").value("Chamado aberto"))
                .andExpect(jsonPath("$[0].dataHora").exists())
                .andExpect(jsonPath("$[1].evento").value(containsString(Topicos.CHAMADO_TECNICO)));
    }

    @Test
    void fechaChamadoRegistraNoHistoricoENaoFechaDuasVezes() throws Exception {
        long id = abrir("FINANCEIRO", "Rafael Alves");

        mockMvc.perform(patch("/api/chamados/{id}/fechar", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FECHADO"));

        mockMvc.perform(patch("/api/chamados/{id}/fechar", id))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/chamados/{id}/historico", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[2].status").value("FECHADO"));
    }

    private String corpo(String categoria, String nome) {
        return """
                {
                  "nomeCliente": "%s",
                  "email": "cliente@email.com",
                  "telefone": "11999990000",
                  "categoria": "%s",
                  "descricao": "Descricao do problema"
                }
                """.formatted(nome, categoria);
    }

    private long abrir(String categoria, String nome) throws Exception {
        String resposta = mockMvc.perform(post("/api/chamados")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo(categoria, nome)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(resposta, "$.id");
        return id.longValue();
    }

    private Map<String, Object> payload(List<ConsumerRecord<String, String>> registros, long id) {
        String chave = String.valueOf(id);
        ConsumerRecord<String, String> registro = registros.stream()
                .filter(r -> chave.equals(r.key()))
                .findFirst()
                .orElseThrow();
        return JsonPath.read(registro.value(), "$");
    }

    private List<ConsumerRecord<String, String>> lerAteEncontrar(String topico, String chave) {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, embeddedKafka.getBrokersAsString());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "teste-" + UUID.randomUUID());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);

        List<ConsumerRecord<String, String>> lidos = new ArrayList<>();
        boolean encontrou = false;
        long limite = System.currentTimeMillis() + 30_000;
        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props)) {
            consumer.subscribe(List.of(topico));
            while (System.currentTimeMillis() < limite) {
                ConsumerRecords<String, String> lote = consumer.poll(Duration.ofMillis(500));
                for (ConsumerRecord<String, String> registro : lote) {
                    lidos.add(registro);
                    if (chave.equals(registro.key())) {
                        encontrou = true;
                    }
                }
                if (encontrou && lote.isEmpty()) {
                    return lidos;
                }
            }
        }
        throw new AssertionError("Mensagem do chamado " + chave + " nao chegou na fila " + topico);
    }
}
