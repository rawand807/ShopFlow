package com.shopflow.backend.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Parametres metier lus dans application.properties (prefixe "shopflow"). */
@Data
@Component
@ConfigurationProperties(prefix = "shopflow")
public class ShopFlowProperties {
    private String currency = "€";
    private BigDecimal shippingFlatRate = new BigDecimal("5.99");
    private BigDecimal freeShippingThreshold = new BigDecimal("150");
    private int lowStockThreshold = 20;
    private String uploadDir = "uploads";
    private String baseUrl = "http://localhost:8080";
    private boolean seedDemoData = true;
}
