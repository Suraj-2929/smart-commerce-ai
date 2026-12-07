package com.smartcommerce.product.service;

import com.smartcommerce.product.model.Product;
import com.smartcommerce.product.repository.ProductRepository;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final VectorStore vectorStore;

    public ProductService(ProductRepository productRepository, VectorStore vectorStore) {
        this.productRepository = productRepository;
        this.vectorStore = vectorStore;
    }

    @Transactional
    public Product createProduct(Product product) {
        Product savedProduct = productRepository.save(product);

        String semanticContent = String.format(
                "Product: %s. Category: %s. Description: %s. Price: %s",
                savedProduct.getName(),
                savedProduct.getCategory(),
                savedProduct.getDescription(),
                savedProduct.getPrice()
        );

        Document aiDocument = new Document(
                semanticContent,
                Map.of(
                        "productId", savedProduct.getId().toString(),
                        "name", savedProduct.getName(),
                        "category", savedProduct.getCategory() != null ? savedProduct.getCategory() : "General"
                )
        );
        vectorStore.add(List.of(aiDocument));

        return savedProduct;
    }

    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    public Product getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found with ID: " + id));
    }

    public List<Product> semanticSearch(String userQuery) {
        List<Document> similarDocs = vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(userQuery)
                        .topK(3)
                        .similarityThreshold(0.5)
                        .build()
        );

        List<Long> matchedIds = similarDocs.stream()
                .map(doc -> Long.valueOf(doc.getMetadata().get("productId").toString()))
                .toList();

        return productRepository.findAllById(matchedIds);
    }

    @Transactional
    public void reduceStock(Long productId, Integer quantity) {
        Product product = getProductById(productId);
        if (product.getStockQuantity() < quantity) {
            throw new RuntimeException("Insufficient stock for product: " + product.getName());
        }
        product.setStockQuantity(product.getStockQuantity() - quantity);
        productRepository.save(product);
    }
}
