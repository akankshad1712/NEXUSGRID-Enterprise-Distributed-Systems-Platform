package com.nexusgrid.gateway.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Injects a {@code X-Correlation-Id} header into every upstream request.
 *
 * <p>If the client already sent one it is propagated unchanged;
 * otherwise a new UUID is generated. This enables end-to-end trace
 * correlation across all services.
 */
@Component
public class CorrelationIdFilter implements GlobalFilter, Ordered {

    private static final Logger log    = LoggerFactory.getLogger(CorrelationIdFilter.class);
    public  static final String HEADER = "X-Correlation-Id";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String correlationId = exchange.getRequest().getHeaders().getFirst(HEADER);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        final String id = correlationId;
        ServerHttpRequest mutated = exchange.getRequest().mutate()
            .header(HEADER, id)
            .build();

        return chain.filter(exchange.mutate().request(mutated).build())
            .doOnSubscribe(s -> log.debug("Gateway routing correlationId={} path={}",
                id, exchange.getRequest().getPath()));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
