package br.com.chamados.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ConfigServerApplicationTest {
    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void forneceConfiguracaoDoTicketService() {
        Map<String, Object> props = propriedades("ticket-service");

        assertThat(String.valueOf(props.get("server.port"))).isEqualTo("8081");
        assertThat(String.valueOf(props.get("spring.datasource.url"))).contains("jdbc:h2:mem:ticketdb");
        assertThat(String.valueOf(props.get("spring.datasource.username"))).isEqualTo("sa");
        assertThat(String.valueOf(props.get("spring.kafka.bootstrap-servers"))).contains("9092");
        assertThat(String.valueOf(props.get("spring.kafka.producer.acks"))).isEqualTo("all");
    }

    @Test
    void forneceConfiguracaoDoTechnicalService() {
        Map<String, Object> props = propriedades("technical-service");

        assertThat(String.valueOf(props.get("server.port"))).isEqualTo("8082");
        assertThat(String.valueOf(props.get("spring.datasource.url"))).contains("jdbc:h2:mem:technicaldb");
        assertThat(String.valueOf(props.get("spring.kafka.bootstrap-servers"))).contains("9092");
        assertThat(String.valueOf(props.get("spring.kafka.consumer.group-id"))).isEqualTo("technical-service");
    }

    @Test
    void forneceConfiguracaoDoFinancialService() {
        Map<String, Object> props = propriedades("financial-service");

        assertThat(String.valueOf(props.get("server.port"))).isEqualTo("8083");
        assertThat(String.valueOf(props.get("spring.datasource.url"))).contains("jdbc:h2:mem:financialdb");
        assertThat(String.valueOf(props.get("spring.kafka.bootstrap-servers"))).contains("9092");
        assertThat(String.valueOf(props.get("spring.kafka.consumer.group-id"))).isEqualTo("financial-service");
    }

    @Test
    void cadaServicoRecebeUmaPortaDiferente() {
        Set<String> portas = Set.of(
                String.valueOf(propriedades("ticket-service").get("server.port")),
                String.valueOf(propriedades("technical-service").get("server.port")),
                String.valueOf(propriedades("financial-service").get("server.port")));

        assertThat(portas).containsExactlyInAnyOrder("8081", "8082", "8083");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Map<String, Object> propriedades(String aplicacao) {
        ResponseEntity<Map> resposta = restTemplate.getForEntity("/{app}/default", Map.class, aplicacao);
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resposta.getBody()).isNotNull();

        List<Map<String, Object>> fontes = (List<Map<String, Object>>) resposta.getBody().get("propertySources");
        assertThat(fontes).as("propertySources de %s", aplicacao).isNotEmpty();

        Map<String, Object> todas = new HashMap<>();
        for (int i = fontes.size() - 1; i >= 0; i--) {
            todas.putAll((Map<String, Object>) fontes.get(i).get("source"));
        }
        return todas;
    }
}
