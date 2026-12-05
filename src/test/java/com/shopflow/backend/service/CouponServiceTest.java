package com.shopflow.backend.service;

import com.shopflow.backend.entity.Coupon;
import com.shopflow.backend.entity.CouponType;
import com.shopflow.backend.exception.BusinessException;
import com.shopflow.backend.repository.CartRepository;
import com.shopflow.backend.repository.CouponRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CouponServiceTest {

    @Mock
    private CouponRepository couponRepository;
    @Mock
    private CartRepository cartRepository;

    private CouponService service;

    @BeforeEach
    void setUp() {
        service = new CouponService(couponRepository, cartRepository, null);
    }

    private Coupon coupon() {
        Coupon c = new Coupon();
        c.setCode("WELCOME10");
        c.setType(CouponType.PERCENT);
        c.setDiscountValue(new BigDecimal("10"));
        c.setActive(true);
        return c;
    }

    @Test
    void validCouponIsReturned() {
        when(couponRepository.findByCodeIgnoreCase("WELCOME10")).thenReturn(Optional.of(coupon()));
        assertThat(service.validateEntity(" welcome10 ".trim()).getCode()).isEqualTo("WELCOME10");
    }

    @Test
    void unknownCodeIsRejected() {
        when(couponRepository.findByCodeIgnoreCase("NOPE")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.validateEntity("NOPE")).isInstanceOf(BusinessException.class);
    }

    @Test
    void expiredCouponIsRejected() {
        Coupon c = coupon();
        c.setExpiryDate(LocalDateTime.now().minusDays(1));
        when(couponRepository.findByCodeIgnoreCase("WELCOME10")).thenReturn(Optional.of(c));
        assertThatThrownBy(() -> service.validateEntity("WELCOME10"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("expiré");
    }

    @Test
    void exhaustedCouponIsRejected() {
        Coupon c = coupon();
        c.setUsageLimit(5);
        c.setUsedCount(5);
        when(couponRepository.findByCodeIgnoreCase("WELCOME10")).thenReturn(Optional.of(c));
        assertThatThrownBy(() -> service.validateEntity("WELCOME10"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("limite");
    }

    @Test
    void inactiveCouponIsRejected() {
        Coupon c = coupon();
        c.setActive(false);
        when(couponRepository.findByCodeIgnoreCase("WELCOME10")).thenReturn(Optional.of(c));
        assertThatThrownBy(() -> service.validateEntity("WELCOME10")).isInstanceOf(BusinessException.class);
    }
}
