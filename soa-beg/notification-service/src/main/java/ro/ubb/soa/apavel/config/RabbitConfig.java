package ro.ubb.soa.apavel.config;

import org.springframework.amqp.core.AnonymousQueue;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Each notification-service replica declares its own exclusive, auto-delete queue bound to the fanout
 * exchange. That way every replica receives every message and can push it to the SSE clients connected to it,
 * which lets the service scale horizontally behind the gateway / load balancer.
 */
@Configuration
public class RabbitConfig {

    @Bean
    public FanoutExchange notificationsExchange(@Value("${app.rabbitmq.notifications-exchange}") String exchange) {
        return new FanoutExchange(exchange, true, false);
    }

    @Bean
    public Queue notificationsQueue() {
        return new AnonymousQueue();
    }

    @Bean
    public Binding notificationsBinding(Queue notificationsQueue, FanoutExchange notificationsExchange) {
        return BindingBuilder.bind(notificationsQueue).to(notificationsExchange);
    }
}
