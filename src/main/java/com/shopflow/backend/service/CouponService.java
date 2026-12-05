package com.shopflow.backend.service;

import com.shopflow.backend.dto.CouponDto;
import com.shopflow.backend.dto.CouponRequest;
import com.shopflow.backend.entity.Coupon;
import com.shopflow.backend.entity.CouponType;
import com.shopflow.backend.exception.BusinessException;
import com.shopflow.backend.exception.ConflictException;
import com.shopflow.backend.exception.ResourceNotFoundException;
import com.shopflow.backend.mapper.CommerceMapper;
import com.shopflow.backend.repository.CartRepository;
import com.shopflow.backend.repository.CouponRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CouponService {

    private final CouponRepository couponRepository;
    private final CartRepository cartRepository;
    private final CommerceMapper mapper;

    /** Renvoie le coupon s'il est utilisable, sinon explique pourquoi il ne l'est pas. */
    public Coupon validateEntity(String code) {
        Coupon c = couponRepository.findByCodeIgnoreCase(code == null ? "" : code.trim())
                .orElseThrow(() -> new BusinessException("Code promo invalide"));
        if (!c.isActive()) {
            throw new BusinessException("Ce code promo n'est plus actif");
        }
        if (c.getExpiryDate() != null && c.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new BusinessException("Ce code promo a expiré");
        }
        if (c.getUsageLimit() > 0 && c.getUsedCount() >= c.getUsageLimit()) {
            throw new BusinessException("Ce code promo a atteint sa limite d'utilisations");
        }
        return c;
    }

    public CouponDto validate(String code) {
        return mapper.toCoupon(validateEntity(code));
    }

    public List<CouponDto> list() {
        return couponRepository.findAll().stream().map(mapper::toCoupon).toList();
    }

    @Transactional
    public CouponDto create(CouponRequest req) {
        String code = normalize(req.getCode());
        if (couponRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Ce code existe déjà");
        }
        Coupon c = new Coupon();
        copy(req, c, code);
        return mapper.toCoupon(couponRepository.save(c));
    }

    @Transactional
    public CouponDto update(Long id, CouponRequest req) {
        Coupon c = couponRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Coupon introuvable"));
        String code = normalize(req.getCode());
        if (couponRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ConflictException("Ce code existe déjà");
        }
        copy(req, c, code);
        return mapper.toCoupon(c);
    }

    @Transactional
    public CouponDto setActive(Long id, boolean active) {
        Coupon c = couponRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Coupon introuvable"));
        c.setActive(active);
        return mapper.toCoupon(c);
    }

    @Transactional
    public void delete(Long id) {
        Coupon c = couponRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Coupon introuvable"));
        cartRepository.clearCoupon(id);
        couponRepository.delete(c);
    }

    @Transactional
    public void incrementUsage(Coupon coupon) {
        coupon.setUsedCount(coupon.getUsedCount() + 1);
    }

    private void copy(CouponRequest req, Coupon c, String code) {
        if (req.getType() == CouponType.PERCENT && req.getDiscountValue().intValue() > 100) {
            throw new BusinessException("Un pourcentage ne peut pas dépasser 100");
        }
        c.setCode(code);
        c.setType(req.getType());
        c.setDiscountValue(req.getDiscountValue());
        c.setExpiryDate(req.getExpiryDate());
        c.setUsageLimit(req.getUsageLimit());
        c.setActive(req.isActive());
    }

    private String normalize(String code) {
        return code.trim().toUpperCase();
    }
}
