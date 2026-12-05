package com.shopflow.backend.seed;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopflow.backend.config.ShopFlowProperties;
import com.shopflow.backend.entity.Address;
import com.shopflow.backend.entity.Category;
import com.shopflow.backend.entity.Coupon;
import com.shopflow.backend.entity.CouponType;
import com.shopflow.backend.entity.Order;
import com.shopflow.backend.entity.OrderItem;
import com.shopflow.backend.entity.OrderStatus;
import com.shopflow.backend.entity.Product;
import com.shopflow.backend.entity.ProductVariant;
import com.shopflow.backend.entity.Review;
import com.shopflow.backend.entity.Role;
import com.shopflow.backend.entity.SellerProfile;
import com.shopflow.backend.entity.User;
import com.shopflow.backend.repository.AddressRepository;
import com.shopflow.backend.repository.CategoryRepository;
import com.shopflow.backend.repository.CouponRepository;
import com.shopflow.backend.repository.OrderRepository;
import com.shopflow.backend.repository.ProductRepository;
import com.shopflow.backend.repository.ReviewRepository;
import com.shopflow.backend.repository.SellerProfileRepository;
import com.shopflow.backend.repository.UserRepository;
import com.shopflow.backend.service.PricingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Charge un jeu de donnees de demonstration au premier demarrage (base vide) :
 * categories, 324 chaussures avec pointures et stocks, vendeurs, clients, coupons, avis et commandes.
 * Desactivable avec shopflow.seed-demo-data=false.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private static final String[] GOOD = {
            "Très confortables dès le premier jour, je recommande.",
            "Superbe qualité pour le prix, conformes aux photos.",
            "Pointure parfaite et finitions soignées. Je rachèterai.",
            "Livraison rapide et chaussures magnifiques.",
            "Elles tiennent bien le pied, je les porte tous les jours."};
    private static final String[] OK = {
            "Très bien dans l'ensemble, un peu fermes au début.",
            "Jolies et solides, la pointure taille normalement.",
            "Bon rapport qualité-prix."};
    private static final String[] MEH = {
            "Correct sans plus, le confort est moyen après quelques heures.",
            "Conformes à la description, mais la semelle est un peu fine."};
    private static final String[] BAD = {
            "Taillent petit, j'ai dû prendre une pointure au-dessus.",
            "Moins belles qu'en photo."};

    private final UserRepository userRepository;
    private final SellerProfileRepository sellerProfileRepository;
    private final AddressRepository addressRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final CouponRepository couponRepository;
    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;
    private final PricingService pricing;
    private final ObjectMapper objectMapper;
    private final ShopFlowProperties props;
    private final PlatformTransactionManager transactionManager;

    private final Random rng = new Random(42);

    @Override
    public void run(String... args) throws Exception {
        if (!props.isSeedDemoData() || userRepository.count() > 0) {
            return;
        }
        JsonNode catalog;
        try (InputStream in = new ClassPathResource("catalog.json").getInputStream()) {
            catalog = objectMapper.readTree(in);
        }
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> seed(catalog));
    }

    private void seed(JsonNode catalog) {
        String adminPwd = passwordEncoder.encode("Admin@123");
        String sellerPwd = passwordEncoder.encode("Seller@123");
        String customerPwd = passwordEncoder.encode("Customer@123");

        // ---------- utilisateurs ----------
        user("admin@shopflow.com", adminPwd, "Admin", "ShopFlow", Role.ADMIN);

        List<User> sellers = new ArrayList<>();
        for (JsonNode s : catalog.get("sellers")) {
            User u = user(s.get("email").asText(), sellerPwd, s.get("firstName").asText(), s.get("lastName").asText(), Role.SELLER);
            SellerProfile p = new SellerProfile();
            p.setUser(u);
            p.setStoreName(s.get("storeName").asText());
            p.setDescription(s.get("description").asText());
            sellerProfileRepository.save(p);
            sellers.add(u);
        }
        // Alias de demonstration facile a retenir : seller@shopflow.com gere la premiere boutique.
        User demoSeller = sellers.get(0);
        demoSeller.setEmail("seller@shopflow.com");
        userRepository.save(demoSeller);

        User main = user("customer@shopflow.com", customerPwd, "Sarra", "Ben Salah", Role.CUSTOMER);
        address(main, "Maison", "12 rue des Lilas", "Lyon", "69003", true);
        address(main, "Bureau", "48 avenue Jean Jaurès", "Lyon", "69007", false);
        List<User> others = new ArrayList<>();
        String[][] names = {{"Amine", "Trabelsi"}, {"Emma", "Laurent"}, {"Yassine", "Gharbi"}, {"Camille", "Dubois"}, {"Nour", "Mansouri"}};
        for (int i = 0; i < names.length; i++) {
            User c = user("client" + (i + 1) + "@shopflow.com", customerPwd, names[i][0], names[i][1], Role.CUSTOMER);
            address(c, "Maison", (10 + i) + " boulevard Victor Hugo", "Paris", "7500" + (i + 1), true);
            others.add(c);
        }

        // ---------- categories ----------
        Map<String, Category> byName = new HashMap<>();
        for (JsonNode root : catalog.get("categories")) {
            Category r = categoryRepository.save(new Category(root.get("name").asText(), root.get("description").asText()));
            byName.put(r.getName(), r);
            for (JsonNode child : root.get("children")) {
                Category c = new Category(child.get("name").asText(), child.get("description").asText());
                c.setParent(r);
                c = categoryRepository.save(c);
                byName.put(c.getName(), c);
            }
        }

        // ---------- coupons ----------
        coupon("WELCOME10", CouponType.PERCENT, "10", null, 0);
        coupon("ETE15", CouponType.PERCENT, "15", LocalDateTime.now().plusDays(60), 100);
        coupon("MOINS20", CouponType.FIXED, "20", LocalDateTime.now().plusDays(30), 50);
        coupon("EXPIRE5", CouponType.FIXED, "5", LocalDateTime.now().minusDays(10), 0);

        // ---------- produits ----------
        List<Product> products = new ArrayList<>();
        for (JsonNode p : catalog.get("products")) {
            Product product = new Product();
            product.setName(p.get("name").asText());
            product.setDescription(p.get("description").asText());
            product.setPrice(new BigDecimal(p.get("price").asText()));
            if (!p.get("promoPrice").isNull()) {
                product.setPromoPrice(new BigDecimal(p.get("promoPrice").asText()));
            }
            product.setSeller(sellers.get(p.get("seller").asInt()));
            product.getCategories().add(byName.get(p.get("category").asText()));
            product.getImages().add(p.get("image").asText());
            product.setSoldCount(p.get("sold").asInt());
            product.setCreatedAt(LocalDateTime.now().minusDays(p.get("daysAgo").asInt()).minusHours(rng.nextInt(20)));
            p.get("sizes").fields().forEachRemaining(e -> {
                ProductVariant v = new ProductVariant();
                v.setProduct(product);
                v.setAttribute("Taille");
                v.setVariantValue(e.getKey());
                v.setExtraStock(e.getValue().asInt());
                product.getVariants().add(v);
            });
            product.recomputeStockFromVariants();
            products.add(product);
        }
        products = productRepository.saveAll(products);

        seedReviews(products, others, main);
        seedOrders(products, main, others);

        log.info("Données de démonstration chargées : {} produits, {} catégories", products.size(), byName.size());
        log.info("Comptes : admin@shopflow.com / Admin@123 | seller@shopflow.com / Seller@123 | customer@shopflow.com / Customer@123");
    }

    // ====================== avis ======================
    private void seedReviews(List<Product> products, List<User> reviewers, User main) {
        Map<Product, double[]> stats = new HashMap<>();
        List<Review> pendingCandidates = new ArrayList<>();
        for (Product p : products) {
            if (rng.nextDouble() > 0.38) {
                continue;
            }
            List<User> pool = new ArrayList<>(reviewers);
            int count = 1 + rng.nextInt(4);
            double sum = 0;
            int n = 0;
            for (int i = 0; i < count && !pool.isEmpty(); i++) {
                User u = pool.remove(rng.nextInt(pool.size()));
                int rating = new int[]{5, 5, 5, 4, 4, 4, 3, 2, 5, 4}[rng.nextInt(10)];
                Review r = review(u, p, rating, LocalDateTime.now().minusDays(rng.nextInt(90)));
                r.setApproved(true);
                reviewRepository.save(r);
                sum += rating;
                n++;
            }
            if (n > 0) {
                p.setReviewCount(n);
                p.setAverageRating(Math.round(sum / n * 10.0) / 10.0);
                stats.put(p, new double[]{sum, n});
            }
        }
        // Quelques avis en attente de moderation pour la demonstration admin.
        int added = 0;
        for (Product p : products) {
            if (added >= 4) {
                break;
            }
            if (!stats.containsKey(p)) {
                User u = reviewers.get(added % reviewers.size());
                reviewRepository.save(review(u, p, 4 + (added % 2), LocalDateTime.now().minusDays(added)));
                added++;
            }
        }
        productRepository.saveAll(stats.keySet());

        // Note moyenne de chaque boutique.
        Map<Long, double[]> perSeller = new HashMap<>();
        for (Map.Entry<Product, double[]> e : stats.entrySet()) {
            double[] acc = perSeller.computeIfAbsent(e.getKey().getSeller().getId(), k -> new double[2]);
            acc[0] += e.getValue()[0];
            acc[1] += e.getValue()[1];
        }
        perSeller.forEach((sellerId, acc) -> sellerProfileRepository.findByUserId(sellerId).ifPresent(sp -> {
            sp.setRating(Math.round(acc[0] / acc[1] * 10.0) / 10.0);
            sellerProfileRepository.save(sp);
        }));
    }

    private Review review(User u, Product p, int rating, LocalDateTime date) {
        String[] pool = rating >= 5 ? GOOD : rating == 4 ? OK : rating == 3 ? MEH : BAD;
        Review r = new Review();
        r.setCustomer(u);
        r.setProduct(p);
        r.setRating(rating);
        r.setComment(pool[rng.nextInt(pool.length)]);
        r.setCreatedAt(date);
        return r;
    }

    // ====================== commandes ======================
    private void seedOrders(List<Product> products, User main, List<User> others) {
        List<Product> available = products.stream()
                .filter(p -> p.getVariants().stream().anyMatch(v -> v.getExtraStock() > 3))
                .toList();
        Set<Long> reviewedByMain = new HashSet<>();

        // Parcours garanti pour le client de demonstration : un exemple par statut.
        OrderStatus[] mainStatuses = {OrderStatus.DELIVERED, OrderStatus.DELIVERED, OrderStatus.SHIPPED,
                OrderStatus.PROCESSING, OrderStatus.PAID, OrderStatus.PENDING, OrderStatus.CANCELLED};
        int[] ageDays = {40, 22, 5, 3, 2, 1, 12};
        for (int i = 0; i < mainStatuses.length; i++) {
            Order o = buildOrder(main, mainStatuses[i], ageDays[i], pick(available, 1 + rng.nextInt(2)));
            if (mainStatuses[i] == OrderStatus.SHIPPED || mainStatuses[i] == OrderStatus.PROCESSING) {
                o.setStatusUnread(true);
            }
        }

        // Historique aleatoire pour alimenter les tableaux de bord.
        OrderStatus[] pool = {OrderStatus.DELIVERED, OrderStatus.DELIVERED, OrderStatus.DELIVERED, OrderStatus.DELIVERED,
                OrderStatus.DELIVERED, OrderStatus.SHIPPED, OrderStatus.PROCESSING, OrderStatus.PAID, OrderStatus.PAID,
                OrderStatus.PENDING, OrderStatus.CANCELLED};
        for (int i = 0; i < 40; i++) {
            OrderStatus st = pool[rng.nextInt(pool.length)];
            int age = st == OrderStatus.DELIVERED ? 10 + rng.nextInt(80) : rng.nextInt(10);
            buildOrder(others.get(rng.nextInt(others.size())), st, age, pick(available, 1 + rng.nextInt(3)));
        }
    }

    private List<Product> pick(List<Product> from, int n) {
        Set<Product> chosen = new HashSet<>();
        while (chosen.size() < n) {
            chosen.add(from.get(rng.nextInt(from.size())));
        }
        return new ArrayList<>(chosen);
    }

    private Order buildOrder(User customer, OrderStatus status, int ageDays, List<Product> items) {
        boolean cancelled = status == OrderStatus.CANCELLED;
        Order order = new Order();
        order.setCustomer(customer);
        order.setStatus(status);
        order.setOrderDate(LocalDateTime.now().minusDays(ageDays).minusHours(rng.nextInt(10)));
        order.setStatusUpdatedAt(order.getOrderDate().plusHours(2L * (status.ordinal() + 1)));
        order.setShippingAddress(addressRepository.findByUserIdAndDefaultAddressTrue(customer.getId())
                .map(Address::toSingleLine).orElse("1 rue de la Paix, 75002 Paris, France"));

        BigDecimal subtotal = BigDecimal.ZERO;
        for (Product p : items) {
            ProductVariant v = p.getVariants().stream().filter(x -> x.getExtraStock() > 3).findFirst().orElse(null);
            if (v == null) {
                continue;
            }
            int qty = 1 + rng.nextInt(2);
            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProduct(p);
            item.setVariant(v);
            item.setProductName(p.getName());
            item.setVariantLabel(v.getLabel());
            item.setImageUrl(p.getImages().isEmpty() ? null : p.getImages().get(0));
            item.setQuantity(qty);
            item.setUnitPrice(pricing.unitPrice(p, v));
            order.getItems().add(item);
            subtotal = subtotal.add(item.getUnitPrice().multiply(BigDecimal.valueOf(qty)));
        }
        PricingService.PriceBreakdown b = pricing.breakdown(subtotal, null);
        order.setSubtotal(b.subtotal());
        order.setDiscount(b.discount());
        order.setShippingCost(b.shipping());
        order.setTotal(b.total());
        order.setRefunded(cancelled && rng.nextBoolean());
        order = orderRepository.save(order);
        order.setOrderNumber(String.format("ORD-%d-%05d", order.getOrderDate().getYear(), order.getId()));
        return orderRepository.save(order);
    }

    // ====================== utilitaires ======================
    private User user(String email, String encodedPassword, String first, String last, Role role) {
        User u = new User();
        u.setEmail(email);
        u.setPassword(encodedPassword);
        u.setFirstName(first);
        u.setLastName(last);
        u.setRole(role);
        u.setCreatedAt(LocalDateTime.now().minusDays(30 + rng.nextInt(60)));
        return userRepository.save(u);
    }

    private void address(User u, String label, String street, String city, String zip, boolean def) {
        Address a = new Address();
        a.setUser(u);
        a.setLabel(label);
        a.setStreet(street);
        a.setCity(city);
        a.setZipCode(zip);
        a.setCountry("France");
        a.setDefaultAddress(def);
        addressRepository.save(a);
    }

    private void coupon(String code, CouponType type, String value, LocalDateTime expiry, int limit) {
        Coupon c = new Coupon();
        c.setCode(code);
        c.setType(type);
        c.setDiscountValue(new BigDecimal(value));
        c.setExpiryDate(expiry);
        c.setUsageLimit(limit);
        c.setActive(true);
        couponRepository.save(c);
    }
}
