package br.com.chamados.ticket.messaging;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {
    @Bean
    public NewTopic topicoChamadoTecnico() {
        return TopicBuilder.name(Topicos.CHAMADO_TECNICO).partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic topicoChamadoFinanceiro() {
        return TopicBuilder.name(Topicos.CHAMADO_FINANCEIRO).partitions(1).replicas(1).build();
    }
}
