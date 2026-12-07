package com.smartcommerce.support.controller;

import com.smartcommerce.support.service.SupportService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/support")
public class SupportController {

    private final SupportService supportService;

    public SupportController(SupportService supportService) {
        this.supportService = supportService;
    }

    @GetMapping("/ask")
    public Map<String, String> askSupport(@RequestParam String question) {
        String reply = supportService.answerCustomerQuestion(question);
        return Map.of(
                "question", question,
                "answer", reply
        );
    }

    @GetMapping("/notifications")
    public Map<String, String> getKafkaAiNotifications() {
        return supportService.getProactiveOrderNotes();
    }
}