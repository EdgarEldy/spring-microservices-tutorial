package com.edgareldy.springmicroservicestutorial.apigateway.filter;

import com.edgareldy.springmicroservicestutorial.apigateway.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Rejects tokens revoked by auth-service (logout, password reset). Runs right after the signature
 * check. If Redis cannot be reached the request fails: a revoked token must not slip through.
 * <p>
 * Created by Edgar Muhamyangabo on 12/27/26
 * Author : Edgar Muhamyangabo
 * Date : 12/27/26
 * Project : spring-microservices-tutorial
 */
@Component
@RequiredArgsConstructor
public class TokenRevocationGatewayFilter implements GlobalFilter, Ordered {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final ReactiveStringRedisTemplate redis;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String header = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            return chain.filter(exchange);
        }
        Claims claims;
        try {
            claims = jwtService.claims(header.substring(BEARER_PREFIX.length()));
        } catch (JwtException ex) {
            // Public routes may carry a stale token: the signature filter already decided.
            return chain.filter(exchange);
        }
        if (claims.getId() == null) {
            return chain.filter(exchange);
        }
        return isRevoked(claims).flatMap(revoked -> {
            if (revoked) {
                exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                return exchange.getResponse().setComplete();
            }
            return chain.filter(exchange);
        });
    }

    private Mono<Boolean> isRevoked(Claims claims) {
        Mono<Boolean> tokenRevoked = redis.hasKey("revoked:jti:" + claims.getId());
        Object userId = claims.get("uid");
        if (userId == null || claims.getIssuedAt() == null) {
            return tokenRevoked;
        }
        long issuedAt = claims.getIssuedAt().toInstant().getEpochSecond();
        Mono<Boolean> issuedBeforeCutoff = redis.opsForValue().get("revoked:user:" + userId)
                .map(cutoff -> issuedAt < Long.parseLong(cutoff))
                .defaultIfEmpty(false);
        return tokenRevoked.flatMap(revoked -> revoked ? Mono.just(true) : issuedBeforeCutoff);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 1;
    }
}
