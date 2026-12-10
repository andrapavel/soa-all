package ro.ubb.soa.apavel.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import ro.ubb.soa.apavel.model.OrderPlacedEvent;

import java.util.stream.Collectors;

@Service
public class EmailKafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(EmailKafkaConsumer.class);

    private final EmailService emailService;
    private final ObjectMapper objectMapper;

    public EmailKafkaConsumer(EmailService emailService, ObjectMapper objectMapper) {
        this.emailService = emailService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "${app.kafka.order-topic}", groupId = "email-service")
    public void listen(String payload) {
        OrderPlacedEvent order;
        try {
            order = objectMapper.readValue(payload, OrderPlacedEvent.class);
        } catch (Exception e) {
            log.error("Skipping malformed order event: {}", payload, e);
            return;
        }
        log.info("Received order {} for {}", order.orderId(), order.emailAddress());

        if (order.emailAddress() == null || order.emailAddress().isBlank()) {
            log.warn("Order {} has no email address, nothing to send", order.orderId());
            return;
        }

        String items = order.items() == null ? "" : order.items().stream()
                .map(i -> " - " + i.name() + ": " + i.price())
                .collect(Collectors.joining("\n"));

        String text = "Hi " + order.customerName() + ",\n\n"
                + "Thank you for your order!\n\n"
                + "Order: " + order.orderId() + "\n"
                + "Items:\n" + items + "\n"
                + "Total: " + order.total() + "\n"
                + "Delivery address: " + order.deliveryAddress() + "\n"
                + "Phone: " + order.phoneNumber() + "\n";

        emailService.sendOrderConfirmationEmail(order.emailAddress(), "Order Confirmation " + order.orderId(), text);
    }
}
