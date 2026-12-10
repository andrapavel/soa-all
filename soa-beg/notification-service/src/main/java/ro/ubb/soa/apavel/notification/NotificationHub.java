package ro.ubb.soa.apavel.notification;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.time.Duration;

/**
 * In-memory pub/sub between the RabbitMQ listener and the connected SSE clients of this instance.
 */
@Component
public class NotificationHub {

    private final Sinks.Many<Notification> sink = Sinks.many().multicast().directBestEffort();

    public void publish(Notification notification) {
        // the listener thread may race with other emitters; retry briefly instead of failing
        sink.emitNext(notification, Sinks.EmitFailureHandler.busyLooping(Duration.ofMillis(100)));
    }

    public Flux<Notification> stream() {
        return sink.asFlux();
    }
}
