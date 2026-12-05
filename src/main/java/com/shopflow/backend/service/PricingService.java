package com.shopflow.backend.service;

import com.shopflow.backend.config.ShopFlowProperties;
import com.shopflow.backend.entity.Coupon;
import com.shopflow.backend.entity.CouponType;
import com.shopflow.backend.entity.Product;
import com.shopflow.backend.entity.ProductVariant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Toutes les regles de prix au meme endroit : panier et commande donnent forcement le meme resultat. */
@Service
@RequiredArgsConstructor
public class PricingService {

    private final ShopFlowProperties props;

    /** Resultat d'un calcul : sous-total, remise, livraison et total TTC. */
    public record PriceBreakdown(BigDecimal subtotal, BigDecimal discount, BigDecimal shipping, BigDecimal total) {
    }

    /** Prix unitaire paye : prix promo s'il existe, plus le supplement eventuel de la variante. */
    public BigDecimal unitPrice(Product product, ProductVariant variant) {
        return scale(product.getEffectivePrice().add(delta(variant)));
    }

    /** Prix unitaire avant promotion (pour afficher le prix barre). */
    public BigDecimal originalUnitPrice(Product product, ProductVariant variant) {
        return scale(product.getPrice().add(delta(variant)));
    }

    public BigDecimal discount(Coupon coupon, BigDecimal subtotal) {
        if (coupon == null || subtotal.signum() <= 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        BigDecimal discount;
        if (coupon.getType() == CouponType.PERCENT) {
            discount = subtotal.multiply(coupon.getDiscountValue()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        } else {
            discount = coupon.getDiscountValue();
        }
        // La remise ne peut jamais depasser le sous-total.
        return scale(discount.min(subtotal));
    }

    /** Livraison offerte au-dela du seuil configure ; rien a payer si le panier est vide. */
    public BigDecimal shipping(BigDecimal amountAfterDiscount) {
        if (amountAfterDiscount.signum() <= 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        if (amountAfterDiscount.compareTo(props.getFreeShippingThreshold()) >= 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        return scale(props.getShippingFlatRate());
    }

    public PriceBreakdown breakdown(BigDecimal subtotal, Coupon coupon) {
        BigDecimal sub = scale(subtotal);
        BigDecimal discount = discount(coupon, sub);
        BigDecimal afterDiscount = sub.subtract(discount);
        BigDecimal shipping = shipping(afterDiscount);
        return new PriceBreakdown(sub, discount, shipping, scale(afterDiscount.add(shipping)));
    }

    private BigDecimal delta(ProductVariant variant) {
        return variant != null && variant.getPriceDelta() != null ? variant.getPriceDelta() : BigDecimal.ZERO;
    }

    private BigDecimal scale(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
