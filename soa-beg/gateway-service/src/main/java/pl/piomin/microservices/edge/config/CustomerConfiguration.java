package pl.piomin.microservices.edge.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CustomerConfiguration {

    // Routes: /api/<service>/** -> lb://<service> (prefix stripped). "lb://" = client-side load balancing over
    // all instances registered in Eureka. X-Gateway-Instance shows which gateway replica served the request.
    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder,
                               @Value("${HOSTNAME:${spring.application.name}}") String instance) {
        return builder.routes()
                .route("restaurant", r -> r.path("/api/store", "/api/store/**")
                        .filters(f -> f.stripPrefix(2).addResponseHeader("X-Gateway-Instance", instance))
                        .uri("lb://sneaker-store-service"))
                .route("order", r -> r.path("/api/order", "/api/order/**")
                        .filters(f -> f.stripPrefix(2).addResponseHeader("X-Gateway-Instance", instance))
                        .uri("lb://order-service"))
                .route("notifications", r -> r.path("/api/notifications/**")
                        .filters(f -> f.stripPrefix(2))
                        .uri("lb://notification-service"))
                .build();
    }

}
