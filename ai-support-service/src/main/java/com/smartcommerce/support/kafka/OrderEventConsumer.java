package com.smartcommerce.support.kafka;

import com.smartcommerce.support.service.SupportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderEventConsumer.class);
    private final SupportService supportService;

    public OrderEventConsumer(SupportService supportService) {
        this.supportService = supportService;
    }

    @KafkaListener(topics = "order-events", groupId = "ai-support-group")
    public void onOrderPlaced(String orderEventJson) {
        log.info("Received OrderPlacedEvent from Kafka: {}", orderEventJson);
        try {
            supportService.generateProactiveOrderNote(orderEventJson);
            log.info("Generated proactive AI customer care note for order event.");
        } catch (Exception e) {
            log.error("Failed to process Kafka order event with AI: {}", e.getMessage());
        }
    }
}