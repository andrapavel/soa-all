package pl.piomin.microservices.edge.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app.security")
public record AppSecurityProperties(String jwtSecret, long tokenTtlMinutes, List<DemoUser> users) {

    public record DemoUser(String username, String password, List<String> roles) {
    }
}
