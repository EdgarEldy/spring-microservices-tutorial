package com.edgareldy.springmicroservicestutorial.apigateway.filter;

import com.edgareldy.springmicroservicestutorial.apigateway.security.JwtService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Mockito unit test for {@link TokenRevocationGatewayFilter}: a revoked token is rejected
 * before routing.
 * <p>
 * Created by Edgar Muhamyangabo on 12/27/26
 * Author : Edgar Muhamyangabo
 * Date : 12/27/26
 * Project : spring-microservices-tutorial
 */
@ExtendWith(MockitoExtension.class)
class TokenRevocationGatewayFilterTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private ReactiveStringRedisTemplate redis;

    @Mock
    private GatewayFilterChain chain;

    @Mock
    private Claims claims;

    @Test
    void _01_ShouldReject_WhenTheTokenWasRevoked() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/orders").header("Authorization", "Bearer token"));
        when(jwtService.claims("token")).thenReturn(claims);
        when(claims.getId()).thenReturn("abc");
        when(redis.hasKey("revoked:jti:abc")).thenReturn(Mono.just(true));

        StepVerifier.create(new TokenRevocationGatewayFilter(jwtService, redis).filter(exchange, chain))
                .verifyComplete();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verify(chain, never()).filter(any());
    }
}
