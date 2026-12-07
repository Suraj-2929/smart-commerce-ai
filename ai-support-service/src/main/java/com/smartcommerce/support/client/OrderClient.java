package com.smartcommerce.support.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.math.BigDecimal;

@FeignClient(name = "ORDER-SERVICE")
public interface OrderClient {

    @GetMapping("/api/orders/{orderNumber}")
    OrderSummary getOrderByNumber(@PathVariable("orderNumber") String orderNumber);

    record OrderSummary(
            Long id,
            String orderNumber,
            Long productId,
            String productName,
            Integer quantity,
            BigDecimal totalAmount,
            String status
    ) {}
}