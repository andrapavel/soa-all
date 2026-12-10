package ro.ubb.soa.apavel.messaging;

import java.time.Instant;
import java.util.List;

/**
 * Integration event published when an order is placed.
 * Kafka (event stream, topic "order-events")  -> email-service
 * RabbitMQ (message broker, exchange "soa.notifications") -> notification-service
 */
public record OrderPlacedEvent(
        String eventType,
        String orderId,
        String username,
        String customerName,
        String emailAddress,
        String deliveryAddress,
        String phoneNumber,
        Float total,
        List<Item> items,
        Instant placedAt) {

    public record Item(String name, Float price) {
    }
}
