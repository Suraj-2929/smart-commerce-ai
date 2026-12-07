package com.smartcommerce.support.tools;

import com.smartcommerce.support.client.OrderClient;
import com.smartcommerce.support.client.OrderClient.OrderSummary;
import com.smartcommerce.support.client.ProductClient;
import com.smartcommerce.support.client.ProductClient.ProductSummary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CommerceSupportTools {

    private static final Logger log = LoggerFactory.getLogger(CommerceSupportTools.class);

    private final OrderClient orderClient;
    private final ProductClient productClient;

    public CommerceSupportTools(OrderClient orderClient, ProductClient productClient) {
        this.orderClient = orderClient;
        this.productClient = productClient;
    }

    @Tool(description = "Fetch live order details including product name, quantity, total price, and status using an order number like ORD-12345678")
    public String getOrderByNumber(String orderNumber) {
        log.info("AI Agent invoking tool getOrderByNumber for: {}", orderNumber);
        try {
            OrderSummary order = orderClient.getOrderByNumber(orderNumber.trim().toUpperCase());
            return String.format(
                    "Order %s: Item='%s', Quantity=%d, Total=INR %s, Status=%s",
                    order.orderNumber(), order.productName(), order.quantity(), order.totalAmount(), order.status()
            );
        } catch (Exception e) {
            return "No order found with order number: " + orderNumber;
        }
    }

    @Tool(description = "Search the SmartCommerce product catalog using natural language to recommend products, check prices, and verify stock availability")
    public String searchProductCatalog(String query) {
        log.info("AI Agent invoking tool searchProductCatalog for: {}", query);
        try {
            List<ProductSummary> products = productClient.semanticSearch(query);
            if (products == null || products.isEmpty()) {
                return "No matching products found in the catalog for: " + query;
            }
            StringBuilder sb = new StringBuilder("Matching products:\n");
            for (ProductSummary p : products) {
                sb.append(String.format("- %s (%s): %s | Price: INR %s | In Stock: %d units\n",
                        p.name(), p.category(), p.description(), p.price(), p.stockQuantity()));
            }
            return sb.toString();
        } catch (Exception e) {
            return "Unable to reach product catalog right now: " + e.getMessage();
        }
    }
}