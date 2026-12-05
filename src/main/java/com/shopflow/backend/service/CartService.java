package com.shopflow.backend.service;

import com.shopflow.backend.dto.CartDto;
import com.shopflow.backend.entity.Cart;
import com.shopflow.backend.entity.CartItem;
import com.shopflow.backend.entity.Product;
import com.shopflow.backend.entity.ProductVariant;
import com.shopflow.backend.exception.BusinessException;
import com.shopflow.backend.exception.ResourceNotFoundException;
import com.shopflow.backend.mapper.CommerceMapper;
import com.shopflow.backend.repository.CartRepository;
import com.shopflow.backend.repository.ProductRepository;
import com.shopflow.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/** Panier persistant en base : il survit a la deconnexion. Le stock est verifie a chaque modification. */
@Service
@RequiredArgsConstructor
@Transactional
public class CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final CouponService couponService;
    private final CommerceMapper mapper;

    @Transactional(readOnly = true)
    public CartDto get(Long userId) {
        return cartRepository.findByCustomerId(userId).map(mapper::toCart).orElseGet(() -> mapper.toCart(emptyCart()));
    }

    @Transactional(readOnly = true)
    public int itemCount(Long userId) {
        return cartRepository.findByCustomerId(userId)
                .map(c -> c.getItems().stream().mapToInt(CartItem::getQuantity).sum()).orElse(0);
    }

    public CartDto addItem(Long userId, Long productId, Long variantId, int quantity) {
        if (quantity < 1) {
            throw new BusinessException("La quantité minimale est 1");
        }
        Cart cart = getOrCreate(userId);
        Product product = productRepository.findByIdAndActiveTrue(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Produit introuvable ou indisponible"));

        ProductVariant variant = null;
        if (!product.getVariants().isEmpty()) {
            if (variantId == null) {
                throw new BusinessException("Veuillez choisir une pointure");
            }
            variant = product.getVariants().stream().filter(v -> v.getId().equals(variantId)).findFirst()
                    .orElseThrow(() -> new BusinessException("Cette pointure n'existe pas pour ce produit"));
        }

        final Long vid = variant == null ? null : variant.getId();
        CartItem existing = cart.getItems().stream()
                .filter(i -> i.getProduct().getId().equals(productId)
                        && Objects.equals(i.getVariant() == null ? null : i.getVariant().getId(), vid))
                .findFirst().orElse(null);

        int newQuantity = quantity + (existing == null ? 0 : existing.getQuantity());
        checkStock(product, variant, newQuantity);

        if (existing != null) {
            existing.setQuantity(newQuantity);
        } else {
            CartItem item = new CartItem();
            item.setCart(cart);
            item.setProduct(product);
            item.setVariant(variant);
            item.setQuantity(quantity);
            cart.getItems().add(item);
        }
        return mapper.toCart(cartRepository.save(cart));
    }

    /** quantity = 0 retire la ligne. */
    public CartDto updateItem(Long userId, Long itemId, int quantity) {
        Cart cart = getOrCreate(userId);
        CartItem item = findItem(cart, itemId);
        if (quantity <= 0) {
            cart.getItems().remove(item);
        } else {
            checkStock(item.getProduct(), item.getVariant(), quantity);
            item.setQuantity(quantity);
        }
        return mapper.toCart(cartRepository.save(cart));
    }

    public CartDto removeItem(Long userId, Long itemId) {
        Cart cart = getOrCreate(userId);
        cart.getItems().remove(findItem(cart, itemId));
        return mapper.toCart(cartRepository.save(cart));
    }

    public CartDto clear(Long userId) {
        Cart cart = getOrCreate(userId);
        cart.getItems().clear();
        cart.setCoupon(null);
        return mapper.toCart(cartRepository.save(cart));
    }

    public CartDto applyCoupon(Long userId, String code) {
        Cart cart = getOrCreate(userId);
        cart.setCoupon(couponService.validateEntity(code));
        return mapper.toCart(cartRepository.save(cart));
    }

    public CartDto removeCoupon(Long userId) {
        Cart cart = getOrCreate(userId);
        cart.setCoupon(null);
        return mapper.toCart(cartRepository.save(cart));
    }

    // ---------- interne ----------
    private void checkStock(Product product, ProductVariant variant, int wanted) {
        int available = variant != null
                ? (variant.getExtraStock() == null ? 0 : variant.getExtraStock())
                : (product.getStock() == null ? 0 : product.getStock());
        if (wanted > available) {
            throw new BusinessException(available == 0
                    ? "Cette pointure est épuisée"
                    : "Stock insuffisant : il reste " + available + " paire(s) disponible(s)");
        }
    }

    private CartItem findItem(Cart cart, Long itemId) {
        return cart.getItems().stream().filter(i -> i.getId().equals(itemId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Article absent du panier"));
    }

    private Cart getOrCreate(Long userId) {
        return cartRepository.findByCustomerId(userId).orElseGet(() -> {
            Cart cart = new Cart();
            cart.setCustomer(userRepository.getReferenceById(userId));
            return cartRepository.save(cart);
        });
    }

    private Cart emptyCart() {
        return new Cart();
    }
}
