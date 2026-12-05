package com.shopflow.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Verifie que le contexte Spring complet demarre (entites, repositories, securite, templates). */
@SpringBootTest
@ActiveProfiles("test")
class ShopFlowApplicationTests {

    @Test
    void contextLoads() {
    }
}
