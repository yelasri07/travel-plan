package com.travelplan.apigateway.filters;

import java.util.List;

import org.apache.hc.core5.http.HttpHeaders;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ServerWebExchange;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelplan.apigateway.services.JwtService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
@Slf4j 
public class JwtAuthFilter implements GlobalFilter {

    private final JwtService jwtService;
    private final StringRedisTemplate redisTemplate;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        final String path = exchange.getRequest().getURI().getPath();

        if (path.startsWith("/auth")) {
            return chain.filter(exchange);
        }

        final String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return unauthorized(exchange);
        }

        try {
            final String token = authHeader.substring(7);
            final String userId = jwtService.extractUserId(token);
            final boolean isAccountDeleted = redisTemplate.opsForValue().get("deleted-users:" + userId) != null ? true
                    : false;

            if (isAccountDeleted) {
                return unauthorized(exchange);
            }

            final List<String> authorities = jwtService.extractAuthorities(token);

            ObjectMapper mapper = new ObjectMapper();
            String authoritiesJson = mapper.writeValueAsString(authorities);

            ServerWebExchange modifiedExchange = exchange.mutate()
                    .request(request -> request.headers(headers -> {
                        headers.set("X-USER-ID", userId);
                        headers.set("X-USER-AUTHORITIES", authoritiesJson);
                    }))
                    .build();

            return chain.filter(modifiedExchange);
        } catch (Exception e) {
            log.error(e.getMessage());
            return unauthorized(exchange);
        }
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        return response.setComplete();
    }
}