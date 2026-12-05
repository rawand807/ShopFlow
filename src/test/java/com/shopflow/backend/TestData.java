package com.shopflow.backend;

import com.shopflow.backend.config.ShopFlowProperties;
import com.shopflow.backend.entity.Address;
import com.shopflow.backend.entity.Cart;
import com.shopflow.backend.entity.CartItem;
import com.shopflow.backend.entity.Product;
import com.shopflow.backend.entity.ProductVariant;
import com.shopflow.backend.entity.Role;
import com.shopflow.backend.entity.User;

import java.math.BigDecimal;

/** Fabriques d'objets de test. */
public final class TestData {

    private TestData() {
    }

    public static ShopFlowProperties props() {
        ShopFlowProperties p = new ShopFlowProperties();
        p.setShippingFlatRate(new BigDecimal("5.99"));
        p.setFreeShippingThreshold(new BigDecimal("150"));
        return p;
    }

    public static User user(Long id, Role role) {
        User u = new User();
        u.setId(id);
        u.setEmail("user" + id + "@test.com");
        u.setFirstName("Prénom" + id);
        u.setLastName("Nom" + id);
        u.setPassword("x");
        u.setRole(role);
        return u;
    }

    /** Produit avec une seule pointure (variante) en stock. */
    public static Product product(Long id, User seller, String price, int variantStock) {
        Product p = new Product();
        p.setId(id);
        p.setName("Sneaker " + id);
        p.setPrice(new BigDecimal(price));
        p.setSeller(seller);
        ProductVariant v = new ProductVariant();
        v.setId(id * 10);
        v.setProduct(p);
        v.setAttribute("Taille");
        v.setVariantValue("42");
        v.setExtraStock(variantStock);
        p.getVariants().add(v);
        p.recomputeStockFromVariants();
        return p;
    }

    public static Cart cartWith(User customer, Product product, int quantity) {
        Cart cart = new Cart();
        cart.setId(1L);
        cart.setCustomer(customer);
        CartItem item = new CartItem();
        item.setId(1L);
        item.setCart(cart);
        item.setProduct(product);
        item.setVariant(product.getVariants().get(0));
        item.setQuantity(quantity);
        cart.getItems().add(item);
        return cart;
    }

    public static Address address(User owner) {
        Address a = new Address();
        a.setId(5L);
        a.setUser(owner);
        a.setStreet("12 rue des Lilas");
        a.setCity("Lyon");
        a.setZipCode("69003");
        a.setCountry("France");
        return a;
    }
}
