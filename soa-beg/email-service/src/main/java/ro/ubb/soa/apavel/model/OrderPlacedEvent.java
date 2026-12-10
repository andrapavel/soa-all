package ro.ubb.soa.apavel.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Consumer-side view of the order-service "order-events" payload.
 * Kept independent of the producer's classes (only shares the JSON contract).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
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
        String placedAt) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(String name, Float price) {
    }
}
