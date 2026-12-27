package com.edgareldy.springmicroservicestutorial.authservice.service.impl;

import com.edgareldy.springmicroservicestutorial.authservice.service.TokenRevocationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

/**
 * Writes revoked token ids and per-user cutoffs to Redis, each with a lifetime no longer than
 * the tokens it covers.
 * <p>
 * Created by Edgar Muhamyangabo on 12/27/26
 * Author : Edgar Muhamyangabo
 * Date : 12/27/26
 * Project : spring-microservices-tutorial
 */
@Service
public class TokenRevocationServiceImpl implements TokenRevocationService {

    private final StringRedisTemplate redis;
    private final Duration tokenLifetime;

    public TokenRevocationServiceImpl(StringRedisTemplate redis, @Value("${jwt.expiration-ms}") long expirationMs) {
        this.redis = redis;
        this.tokenLifetime = Duration.ofMillis(expirationMs);
    }

    @Override
    public void revoke(String jti, Instant expiresAt) {
        Duration remaining = Duration.between(Instant.now(), expiresAt);
        if (!remaining.isNegative() && !remaining.isZero()) {
            redis.opsForValue().set("revoked:jti:" + jti, "1", remaining);
        }
    }

    @Override
    public void revokeAllFor(Long userId) {
        // Once a token lifetime has passed, every token issued before now has expired anyway.
        redis.opsForValue().set("revoked:user:" + userId, String.valueOf(Instant.now().getEpochSecond()), tokenLifetime);
    }
}
