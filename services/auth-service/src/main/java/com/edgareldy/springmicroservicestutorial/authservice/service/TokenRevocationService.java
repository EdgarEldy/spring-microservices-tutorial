package com.edgareldy.springmicroservicestutorial.authservice.service;

import java.time.Instant;

/**
 * Publishes revocations to the store the API gateway checks on every request.
 * <p>
 * Created by Edgar Muhamyangabo on 12/27/26
 * Author : Edgar Muhamyangabo
 * Date : 12/27/26
 * Project : spring-microservices-tutorial
 */
public interface TokenRevocationService {

    /** Revokes one token until it expires on its own. */
    void revoke(String jti, Instant expiresAt);

    /** Revokes every token issued to the user before now. */
    void revokeAllFor(Long userId);
}
