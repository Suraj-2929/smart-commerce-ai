package com.smartcommerce.support.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.List;

@FeignClient(name = "PRODUCT-SERVICE")
public interface ProductClient {

    @GetMapping("/api/products/search")
    List<ProductSummary> semanticSearch(@RequestParam("query") String query);

    record ProductSummary(
            Long id,
            String name,
            String description,
            String category,
            BigDecimal price,
            Integer stockQuantity
    ) {}
}