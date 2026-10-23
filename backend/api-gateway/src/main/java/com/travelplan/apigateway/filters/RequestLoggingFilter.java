package com.travelplan.apigateway.filters;

import java.util.UUID;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ServerWebExchange;

import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

@Service
@Slf4j
public class RequestLoggingFilter implements GlobalFilter, Ordered {

    private static final String REQUEST_ID = "X-Request-ID";

    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            GatewayFilterChain chain) {

        String requestId = UUID.randomUUID().toString();
        String method = String.valueOf(
                exchange.getRequest().getMethod());
                
        String path = exchange.getRequest().getURI().getPath();

        ServerWebExchange modifiedExchange = exchange.mutate()
                .request(request -> request.headers(headers ->
                        headers.set(REQUEST_ID, requestId)))
                .build();

        ServerHttpResponse response = modifiedExchange.getResponse();
        response.getHeaders().set(REQUEST_ID, requestId);

        long start = System.currentTimeMillis();

        log.info(
                "requestId={} method={} path={} event=request_received",
                requestId, method, path
        );

        return chain.filter(modifiedExchange)
                .doFinally(signal -> log.info(
                        "requestId={} method={} path={} status={} durationMs={} event=request_completed",
                        requestId,
                        method,
                        path,
                        response.getStatusCode(),
                        System.currentTimeMillis() - start
                ));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
