package com.nexusgrid.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * Reactive security configuration for Spring Cloud Gateway.
 *
 * <p>JWTs are validated at the edge with the issuer-uri from configuration.
 * Fine-grained RBAC (ADMIN / OPERATOR / CUSTOMER realm roles) is enforced by
 * each downstream resource server; the gateway only authenticates and forwards
 * the Authorization header.
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Value("${nexusgrid.security.disabled:false}")
    private boolean securityDisabled;

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
        http.csrf(ServerHttpSecurity.CsrfSpec::disable);

        if (securityDisabled) {
            http.authorizeExchange(ex -> ex.anyExchange().permitAll());
        } else {
            http.authorizeExchange(ex -> ex
                    .pathMatchers("/actuator/health/**", "/actuator/prometheus",
                                  "/actuator/info").permitAll()
                    .anyExchange().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt());
        }

        return http.build();
    }
}
