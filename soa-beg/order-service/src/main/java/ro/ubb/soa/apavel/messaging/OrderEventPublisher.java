package ro.ubb.soa.apavel.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import ro.ubb.soa.apavel.model.SneakerStoreOrder;

import java.time.Instant;
import java.util.List;

@Component
public class OrderEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OrderEventPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    private final String orderTopic;
    private final String notificationsExchange;

    public OrderEventPublisher(KafkaTemplate<String, String> kafkaTemplate,
                               RabbitTemplate rabbitTemplate,
                               ObjectMapper objectMapper,
                               @Value("${app.kafka.order-topic}") String orderTopic,
                               @Value("${app.rabbitmq.notifications-exchange}") String notificationsExchange) {
        this.kafkaTemplate = kafkaTemplate;
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
        this.orderTopic = orderTopic;
        this.notificationsExchange = notificationsExchange;
    }

    /**
     * The order is already stored at this point, so a broker outage must not fail the request:
     * failures are logged instead of propagated.
     */
    public void publishOrderPlaced(SneakerStoreOrder order) {
        String payload;
        try {
            payload = objectMapper.writeValueAsString(toEvent(order));
        } catch (JsonProcessingException e) {
            log.error("Could not serialize order {}", order.getOrderId(), e);
            return;
        }

        try {
            kafkaTemplate.send(orderTopic, order.getOrderId(), payload)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.warn("Kafka: failed to publish order {}: {}", order.getOrderId(), ex.getMessage());
                        } else {
                            log.info("Kafka: published order {} to {}", order.getOrderId(), orderTopic);
                        }
                    });
        } catch (Exception e) {
            log.warn("Kafka: failed to publish order {}: {}", order.getOrderId(), e.getMessage());
        }

        try {
            rabbitTemplate.convertAndSend(notificationsExchange, "", payload, message -> {
                message.getMessageProperties().setContentType(MessageProperties.CONTENT_TYPE_JSON);
                return message;
            });
            log.info("RabbitMQ: published order {} to {}", order.getOrderId(), notificationsExchange);
        } catch (Exception e) {
            log.warn("RabbitMQ: failed to publish order {}: {}", order.getOrderId(), e.getMessage());
        }
    }

    private static OrderPlacedEvent toEvent(SneakerStoreOrder order) {
        List<OrderPlacedEvent.Item> items = order.getItems() == null ? List.of() : order.getItems().stream()
                .map(i -> new OrderPlacedEvent.Item(i.getName(), i.getPrice()))
                .toList();
        return new OrderPlacedEvent(
                "ORDER_PLACED",
                order.getOrderId(),
                order.getUsername(),
                order.getName(),
                order.getEmailAddress(),
                order.getDeliveryAddress(),
                order.getPhoneNumber(),
                order.getPrice(),
                items,
                Instant.now());
    }
}
