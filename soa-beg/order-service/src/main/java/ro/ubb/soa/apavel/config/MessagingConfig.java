package ro.ubb.soa.apavel.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class MessagingConfig {

    // Kafka topic used as an event stream (consumed by email-service, can be replayed by new consumers)
    @Bean
    public NewTopic orderEventsTopic(@Value("${app.kafka.order-topic}") String topic) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }

    // RabbitMQ fanout exchange: every notification-service instance gets its own queue bound to it
    @Bean
    public FanoutExchange notificationsExchange(@Value("${app.rabbitmq.notifications-exchange}") String exchange) {
        return new FanoutExchange(exchange, true, false);
    }
}
