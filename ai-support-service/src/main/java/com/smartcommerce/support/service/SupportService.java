package com.smartcommerce.support.service;

import com.smartcommerce.support.tools.CommerceSupportTools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class SupportService {

    private static final Logger log = LoggerFactory.getLogger(SupportService.class);
    private static final Pattern ORDER_PATTERN = Pattern.compile("ORD-[A-Z0-9]+", Pattern.CASE_INSENSITIVE);

    private final ChatClient chatClient;
    private final CommerceSupportTools commerceTools;
    private final Map<String, String> proactiveOrderNotes = Collections.synchronizedMap(new LinkedHashMap<>());

    public SupportService(ChatClient.Builder chatClientBuilder, CommerceSupportTools commerceTools) {
        this.commerceTools = commerceTools;
        this.chatClient = chatClientBuilder
                .defaultSystem("""
                        You are the SmartCommerce AI Customer Support Assistant.
                        Always use your tools to check live order status or search the product catalog before answering.
                        Never guess order statuses, prices, or stock levels. Keep answers concise, polite, and helpful.
                        """)
                .defaultTools(commerceTools)
                .build();
    }

    public String answerCustomerQuestion(String question) {
        try {
            return chatClient.prompt()
                    .user(question)
                    .call()
                    .content();
        } catch (Exception e) {
            log.warn("Gemini temporarily unavailable ({}), executing direct tool fallback.", e.getMessage());
            Matcher matcher = ORDER_PATTERN.matcher(question);
            if (matcher.find()) {
                return "[Live Tool Fallback] " + commerceTools.getOrderByNumber(matcher.group());
            }
            return "[Live Tool Fallback]\n" + commerceTools.searchProductCatalog(question);
        }
    }

    public void generateProactiveOrderNote(String orderEventJson) {
        String noteKey = "EVENT-" + (proactiveOrderNotes.size() + 1);
        try {
            String aiNote = chatClient.prompt()
                    .user("A customer just placed this order: " + orderEventJson +
                          "\nWrite a friendly 2-sentence order confirmation and practical product care tip.")
                    .call()
                    .content();
            proactiveOrderNotes.put(noteKey, aiNote);
        } catch (Exception e) {
            log.warn("Gemini temporarily unavailable for Kafka event ({}), storing fallback confirmation.", e.getMessage());
            proactiveOrderNotes.put(noteKey, "Order confirmed via Kafka: " + orderEventJson);
        }
    }

    public Map<String, String> getProactiveOrderNotes() {
        return proactiveOrderNotes;
    }
}