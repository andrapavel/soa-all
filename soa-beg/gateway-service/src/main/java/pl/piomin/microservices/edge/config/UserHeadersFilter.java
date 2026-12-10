package pl.piomin.microservices.edge.config;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.stream.Collectors;

/**
 * Propagates the authenticated identity to the internal microservices as trusted headers.
 * Any incoming X-User-* headers are removed first, so clients cannot spoof them.
 */
@Component
public class UserHeadersFilter implements GlobalFilter, Ordered {

    public static final String USER_NAME_HEADER = "X-User-Name";
    public static final String USER_ROLES_HEADER = "X-User-Roles";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return exchange.getPrincipal()
                .filter(JwtAuthenticationToken.class::isInstance)
                .cast(JwtAuthenticationToken.class)
                .map(auth -> withUserHeaders(exchange, auth))
                .switchIfEmpty(Mono.fromSupplier(() -> withUserHeaders(exchange, null)))
                .flatMap(chain::filter);
    }

    private ServerWebExchange withUserHeaders(ServerWebExchange exchange, JwtAuthenticationToken auth) {
        return exchange.mutate()
                .request(request -> request.headers(headers -> {
                    headers.remove(USER_NAME_HEADER);
                    headers.remove(USER_ROLES_HEADER);
                    if (auth != null) {
                        headers.set(USER_NAME_HEADER, auth.getName());
                        headers.set(USER_ROLES_HEADER, auth.getAuthorities().stream()
                                .map(GrantedAuthority::getAuthority)
                                .map(a -> a.startsWith("ROLE_") ? a.substring(5) : a)
                                .collect(Collectors.joining(",")));
                    }
                }))
                .build();
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
