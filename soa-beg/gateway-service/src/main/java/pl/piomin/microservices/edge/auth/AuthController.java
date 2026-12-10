package pl.piomin.microservices.edge.auth;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.ReactiveAuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import pl.piomin.microservices.edge.config.AppSecurityProperties;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final ReactiveAuthenticationManager authenticationManager;
    private final JwtEncoder jwtEncoder;
    private final Duration tokenTtl;

    public AuthController(ReactiveAuthenticationManager authenticationManager,
                          JwtEncoder jwtEncoder,
                          AppSecurityProperties properties) {
        this.authenticationManager = authenticationManager;
        this.jwtEncoder = jwtEncoder;
        this.tokenTtl = Duration.ofMinutes(properties.tokenTtlMinutes());
    }

    @PostMapping("/login")
    public Mono<LoginResponse> login(@RequestBody LoginRequest request) {
        if (request == null || request.username() == null || request.password() == null) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "username and password are required"));
        }
        return authenticationManager
                .authenticate(new UsernamePasswordAuthenticationToken(request.username(), request.password()))
                .onErrorMap(AuthenticationException.class,
                        e -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password"))
                .map(auth -> {
                    List<String> roles = auth.getAuthorities().stream()
                            .map(GrantedAuthority::getAuthority)
                            .map(a -> a.startsWith("ROLE_") ? a.substring(5) : a)
                            .toList();
                    Instant now = Instant.now();
                    Instant expiresAt = now.plus(tokenTtl);
                    JwtClaimsSet claims = JwtClaimsSet.builder()
                            .issuer("soa-gateway")
                            .subject(auth.getName())
                            .issuedAt(now)
                            .expiresAt(expiresAt)
                            .claim("roles", roles)
                            .build();
                    String token = jwtEncoder.encode(JwtEncoderParameters.from(
                            JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
                    return new LoginResponse(token, auth.getName(), roles, expiresAt);
                });
    }

    public record LoginRequest(String username, String password) {
    }

    public record LoginResponse(String token, String username, List<String> roles, Instant expiresAt) {
    }
}
