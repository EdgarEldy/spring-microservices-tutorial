package com.edgareldy.springmicroservicestutorial.orderservice.client.fallback;

import feign.FeignException;

/**
 * Finds the Feign answer inside the wrappers added around a protected call, so that a
 * fallback can tell a refusal or a missing record from an outage.
 * <p>
 * Created by Edgar Muhamyangabo on 12/27/26
 * Author : Edgar Muhamyangabo
 * Date : 12/27/26
 * Project : spring-microservices-tutorial
 */
final class FeignFailures {

    private FeignFailures() {
    }

    /** The HTTP answer behind a failure, which the circuit breaker may have wrapped. */
    static Throwable unwrap(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof FeignException) {
                return cause;
            }
        }
        return failure;
    }
}
