package ro.ubb.soa.apavel.notification;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
public class NotificationListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationListener.class);

    private final NotificationHub hub;
    private final ObjectMapper objectMapper;

    public NotificationListener(NotificationHub hub, ObjectMapper objectMapper) {
        this.hub = hub;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = "#{notificationsQueue.name}")
    public void onMessage(Message message) {
        String body = new String(message.getBody(), StandardCharsets.UTF_8);
        try {
            JsonNode json = objectMapper.readTree(body);
            String type = json.path("eventType").asText("NOTIFICATION");
            String username = json.path("username").asText(null);
            log.info("Received {} for user {}", type, username);
            hub.publish(new Notification(type, username, body));
        } catch (Exception e) {
            log.warn("Ignoring malformed notification: {}", body);
        }
    }
}
