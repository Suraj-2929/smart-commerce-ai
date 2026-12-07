package com.smartcommerce.order.service;

import com.smartcommerce.order.client.ProductClient;
import com.smartcommerce.order.model.Order;
import com.smartcommerce.order.repository.OrderRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private static final String ORDER_TOPIC = "order-events";

    private final OrderRepository orderRepository;
    private final ProductClient productClient;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public OrderService(OrderRepository orderRepository,
                        ProductClient productClient,
                        KafkaTemplate<String, String> kafkaTemplate) {
        this.orderRepository = orderRepository;
        this.productClient = productClient;
        this.kafkaTemplate = kafkaTemplate;
    }

    @CircuitBreaker(name = "productServiceCB", fallbackMethod = "placeOrderFallback")
    public Order placeOrder(Long productId, Integer quantity) {
        // 1. Fetch product details synchronously from product-service via Feign
        ProductClient.ProductResponse product = productClient.getProductById(productId);

        if (product.stockQuantity() < quantity) {
            throw new IllegalArgumentException("Insufficient stock for " + product.name());
        }

        // 2. Deduct stock in product-service
        productClient.reduceStock(productId, quantity);

        // 3. Save confirmed order to PostgreSQL
        Order order = new Order();
        order.setOrderNumber("ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        order.setProductId(product.id());
        order.setProductName(product.name());
        order.setQuantity(quantity);
        order.setTotalAmount(product.price().multiply(BigDecimal.valueOf(quantity)));
        order.setStatus("CONFIRMED");
        order.setCreatedAt(LocalDateTime.now());

        Order savedOrder = orderRepository.save(order);

        // 4. Publish asynchronous event to Kafka topic 'order-events'
        String eventPayload = String.format(
                "{\"orderNumber\":\"%s\",\"productId\":%d,\"productName\":\"%s\",\"quantity\":%d,\"totalAmount\":%s,\"status\":\"%s\"}",
                savedOrder.getOrderNumber(),
                savedOrder.getProductId(),
                savedOrder.getProductName(),
                savedOrder.getQuantity(),
                savedOrder.getTotalAmount(),
                savedOrder.getStatus()
        );
        kafkaTemplate.send(ORDER_TOPIC, savedOrder.getOrderNumber(), eventPayload);
        log.info("Published OrderPlacedEvent to Kafka: {}", eventPayload);

        return savedOrder;
    }

    // Resilience4j Fallback: runs automatically if product-service is down or Circuit Breaker is OPEN
    public Order placeOrderFallback(Long productId, Integer quantity, Throwable throwable) {
        log.warn("Circuit Breaker fallback triggered for productId={}: {}", productId, throwable.getMessage());

        Order fallbackOrder = new Order();
        fallbackOrder.setOrderNumber("ORD-PENDING-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        fallbackOrder.setProductId(productId);
        fallbackOrder.setProductName("Unavailable (Product Service Degraded)");
        fallbackOrder.setQuantity(quantity);
        fallbackOrder.setTotalAmount(BigDecimal.ZERO);
        fallbackOrder.setStatus("PENDING_VERIFICATION");
        fallbackOrder.setCreatedAt(LocalDateTime.now());

        return orderRepository.save(fallbackOrder);
    }

    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    public Order getOrderByNumber(String orderNumber) {
        return orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderNumber));
    }
}