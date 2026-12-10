package ro.ubb.soa.apavel.notification;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.Arrays;

/**
 * Server-Sent Events endpoint. Only reachable through the gateway, which validates the JWT and
 * forwards the user identity in the X-User-Name / X-User-Roles headers.
 */
@RestController
public class NotificationController {

    private final NotificationHub hub;

    public NotificationController(NotificationHub hub) {
        this.hub = hub;
    }

    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> stream(@RequestHeader(value = "X-User-Name", required = false) String username,
                                                @RequestHeader(value = "X-User-Roles", required = false) String roles) {
        if (username == null || username.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        boolean admin = roles != null && Arrays.asList(roles.split(",")).contains("ADMIN");

        Flux<ServerSentEvent<String>> events = hub.stream()
                .filter(n -> admin || n.username() == null || n.username().equals(username))
                .map(n -> ServerSentEvent.<String>builder().event(n.type()).data(n.data()).build());

        // keep-alive comments so proxies (nginx, gateway) don't close idle connections
        Flux<ServerSentEvent<String>> heartbeat = Flux.interval(Duration.ofSeconds(15))
                .map(i -> ServerSentEvent.<String>builder().comment("keep-alive").build());

        ServerSentEvent<String> hello = ServerSentEvent.<String>builder().event("CONNECTED").data("connected").build();

        return Flux.concat(Flux.just(hello), Flux.merge(events, heartbeat));
    }
}
