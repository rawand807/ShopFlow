package com.shopflow.backend.service;

import com.shopflow.backend.TestData;
import com.shopflow.backend.entity.Coupon;
import com.shopflow.backend.entity.CouponType;
import com.shopflow.backend.entity.Product;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class PricingServiceTest {

    private final PricingService pricing = new PricingService(TestData.props());

    private Coupon coupon(CouponType type, String value) {
        Coupon c = new Coupon();
        c.setType(type);
        c.setDiscountValue(new BigDecimal(value));
        return c;
    }

    @Test
    void percentCouponReducesSubtotal() {
        PricingService.PriceBreakdown b = pricing.breakdown(new BigDecimal("100.00"), coupon(CouponType.PERCENT, "10"));
        assertThat(b.discount()).isEqualByComparingTo("10.00");
        // 90 € < 150 € : livraison payante
        assertThat(b.shipping()).isEqualByComparingTo("5.99");
        assertThat(b.total()).isEqualByComparingTo("95.99");
    }

    @Test
    void fixedCouponCannotExceedSubtotal() {
        PricingService.PriceBreakdown b = pricing.breakdown(new BigDecimal("12.00"), coupon(CouponType.FIXED, "20"));
        assertThat(b.discount()).isEqualByComparingTo("12.00");
        assertThat(b.total()).isEqualByComparingTo("0.00");
        assertThat(b.shipping()).isEqualByComparingTo("0.00");
    }

    @Test
    void shippingIsFreeFromThreshold() {
        assertThat(pricing.shipping(new BigDecimal("150.00"))).isEqualByComparingTo("0.00");
        assertThat(pricing.shipping(new BigDecimal("149.99"))).isEqualByComparingTo("5.99");
    }

    @Test
    void thresholdAppliesAfterDiscount() {
        PricingService.PriceBreakdown b = pricing.breakdown(new BigDecimal("160.00"), coupon(CouponType.PERCENT, "10"));
        // 160 - 16 = 144 € : sous le seuil, la livraison redevient payante
        assertThat(b.shipping()).isEqualByComparingTo("5.99");
        assertThat(b.total()).isEqualByComparingTo("149.99");
    }

    @Test
    void unitPriceUsesPromoAndVariantDelta() {
        Product p = TestData.product(1L, TestData.user(9L, com.shopflow.backend.entity.Role.SELLER), "100.00", 5);
        p.setPromoPrice(new BigDecimal("80.00"));
        p.getVariants().get(0).setPriceDelta(new BigDecimal("5.00"));
        assertThat(pricing.unitPrice(p, p.getVariants().get(0))).isEqualByComparingTo("85.00");
        assertThat(pricing.originalUnitPrice(p, p.getVariants().get(0))).isEqualByComparingTo("105.00");
    }
}
