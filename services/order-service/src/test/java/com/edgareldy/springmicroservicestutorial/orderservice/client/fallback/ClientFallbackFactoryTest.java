package com.edgareldy.springmicroservicestutorial.orderservice.client.fallback;

import com.edgareldy.springmicroservicestutorial.commonlib.exception.BusinessRuleException;
import com.edgareldy.springmicroservicestutorial.commonlib.exception.ResourceNotFoundException;
import feign.FeignException;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.concurrent.ExecutionException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

/**
 * Unit tests for the two Feign fallback factories: what each kind of failure, wrapped or not,
 * becomes for the caller.
 * <p>
 * Created by Edgar Muhamyangabo on 12/27/26
 * Author : Edgar Muhamyangabo
 * Date : 12/27/26
 * Project : spring-microservices-tutorial
 */
class ClientFallbackFactoryTest {

    @Test
    void _01_ShouldReportNotFound_WhenTheNotFoundAnswerIsWrapped() {
        Throwable cause = new ExecutionException(mock(FeignException.NotFound.class));

        assertThatThrownBy(() -> new ProductClientFallbackFactory().create(cause).getProduct(1L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void _02_ShouldDenyAccess_WhenTheCustomerBelongsToAnotherUser() {
        Throwable cause = new ExecutionException(mock(FeignException.Forbidden.class));

        assertThatThrownBy(() -> new CustomerClientFallbackFactory().create(cause).getCustomer(1L))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void _03_ShouldReportTheServiceUnavailable_WhenTheCallFailsForAnotherReason() {
        assertThatThrownBy(() -> new ProductClientFallbackFactory().create(new IllegalStateException()).getProduct(1L))
                .isInstanceOf(BusinessRuleException.class);
    }
}
