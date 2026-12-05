package com.shopflow.backend.service;

import com.shopflow.backend.dto.PageResponse;
import com.shopflow.backend.dto.ProductDetailDto;
import com.shopflow.backend.dto.ProductFilter;
import com.shopflow.backend.dto.ProductRequest;
import com.shopflow.backend.dto.ProductSummaryDto;
import com.shopflow.backend.dto.ReviewDto;
import com.shopflow.backend.dto.VariantRequest;
import com.shopflow.backend.entity.Category;
import com.shopflow.backend.entity.Product;
import com.shopflow.backend.entity.ProductVariant;
import com.shopflow.backend.entity.SellerProfile;
import com.shopflow.backend.exception.BusinessException;
import com.shopflow.backend.exception.ForbiddenOperationException;
import com.shopflow.backend.exception.ResourceNotFoundException;
import com.shopflow.backend.mapper.CatalogMapper;
import com.shopflow.backend.repository.CategoryRepository;
import com.shopflow.backend.repository.ProductRepository;
import com.shopflow.backend.repository.ProductSpecifications;
import com.shopflow.backend.repository.ReviewRepository;
import com.shopflow.backend.repository.SellerProfileRepository;
import com.shopflow.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private static final String DEFAULT_ATTRIBUTE = "Taille";

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final CategoryService categoryService;
    private final UserRepository userRepository;
    private final SellerProfileRepository sellerProfileRepository;
    private final ReviewRepository reviewRepository;
    private final CatalogMapper mapper;

    // ====================== lecture ======================

    /** Recherche filtree et paginee. categoryId inclut les sous-categories. */
    public PageResponse<ProductSummaryDto> search(ProductFilter filter, Long categoryId, Pageable pageable) {
        if (categoryId != null) {
            filter.setCategoryIds(categoryService.descendantIds(categoryId));
        }
        return PageResponse.from(productRepository.findAll(ProductSpecifications.fromFilter(filter), pageable)
                .map(mapper::toSummary));
    }

    /** Fiche publique : produit actif uniquement. */
    public ProductDetailDto getPublic(Long id) {
        Product p = productRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit introuvable"));
        return toDetail(p);
    }

    /** Fiche pour edition : le vendeur proprietaire (ou un admin) peut voir un produit desactive. */
    public ProductDetailDto getForManagement(Long id, Long actorId, boolean admin) {
        return toDetail(ownedProduct(id, actorId, admin));
    }

    public List<ProductSummaryDto> topSelling(int limit) {
        return top(new ProductFilter(), Sort.by(Sort.Direction.DESC, "soldCount"), limit);
    }

    public List<ProductSummaryDto> newest(int limit) {
        return top(new ProductFilter(), Sort.by(Sort.Direction.DESC, "createdAt"), limit);
    }

    public List<ProductSummaryDto> onSale(int limit) {
        ProductFilter f = new ProductFilter();
        f.setOnSale(true);
        f.setInStockOnly(true);
        return top(f, Sort.by(Sort.Direction.DESC, "soldCount"), limit);
    }

    /** Produits de la meme categorie, les plus vendus d'abord. */
    public List<ProductSummaryDto> related(Long productId, int limit) {
        Product p = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Produit introuvable"));
        if (p.getCategories().isEmpty()) {
            return List.of();
        }
        ProductFilter f = new ProductFilter();
        f.setCategoryIds(Set.of(p.getCategories().iterator().next().getId()));
        return top(f, Sort.by(Sort.Direction.DESC, "soldCount"), limit + 1).stream()
                .filter(s -> !s.getId().equals(productId)).limit(limit).toList();
    }

    public List<ProductSummaryDto> lowStock(Long sellerId, int threshold) {
        return productRepository.findBySellerIdAndActiveTrueAndStockLessThanOrderByStockAsc(sellerId, threshold)
                .stream().map(mapper::toSummary).toList();
    }

    // ====================== ecriture ======================

    @Transactional
    public ProductDetailDto create(ProductRequest req, Long sellerId) {
        Product p = new Product();
        p.setSeller(userRepository.getReferenceById(sellerId));
        p.setActive(req.getActive() == null || req.getActive());
        apply(p, req);
        return toDetail(productRepository.save(p));
    }

    @Transactional
    public ProductDetailDto update(Long id, ProductRequest req, Long actorId, boolean admin) {
        Product p = ownedProduct(id, actorId, admin);
        if (req.getActive() != null) {
            p.setActive(req.getActive());
        }
        apply(p, req);
        return toDetail(p);
    }

    /** Suppression logique : le produit disparait du catalogue mais reste lisible dans les anciennes commandes. */
    @Transactional
    public ProductDetailDto setActive(Long id, boolean active, Long actorId, boolean admin) {
        Product p = ownedProduct(id, actorId, admin);
        p.setActive(active);
        return toDetail(p);
    }

    // ====================== interne ======================

    private List<ProductSummaryDto> top(ProductFilter filter, Sort sort, int limit) {
        return productRepository.findAll(ProductSpecifications.fromFilter(filter), PageRequest.of(0, limit, sort))
                .map(mapper::toSummary).getContent();
    }

    private Product ownedProduct(Long id, Long actorId, boolean admin) {
        Product p = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit introuvable"));
        if (!admin && !p.getSeller().getId().equals(actorId)) {
            throw new ForbiddenOperationException("Ce produit appartient à un autre vendeur");
        }
        return p;
    }

    private ProductDetailDto toDetail(Product p) {
        String sellerName = sellerProfileRepository.findByUserId(p.getSeller().getId())
                .map(SellerProfile::getStoreName)
                .orElse(p.getSeller().getFullName());
        List<ReviewDto> reviews = reviewRepository
                .findByProductIdAndApprovedTrue(p.getId(), PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt")))
                .map(mapper::toReview).getContent();
        return mapper.toDetail(p, sellerName, reviews);
    }

    /** Copie les champs de la requete dans l'entite et valide les regles metier. */
    private void apply(Product p, ProductRequest req) {
        BigDecimal price = req.getPrice();
        BigDecimal promo = req.getPromoPrice();
        if (promo != null && promo.signum() <= 0) {
            promo = null;
        }
        if (promo != null && promo.compareTo(price) >= 0) {
            throw new BusinessException("Le prix promo doit être inférieur au prix normal");
        }

        Set<Category> categories = new HashSet<>();
        if (req.getCategoryIds() != null) {
            for (Long cid : req.getCategoryIds()) {
                categories.add(categoryRepository.findById(cid)
                        .orElseThrow(() -> new BusinessException("Catégorie introuvable : " + cid)));
            }
        }
        if (categories.isEmpty()) {
            throw new BusinessException("Choisissez au moins une catégorie");
        }

        p.setName(req.getName().trim());
        p.setDescription(req.getDescription());
        p.setPrice(price);
        p.setPromoPrice(promo);
        p.getCategories().clear();
        p.getCategories().addAll(categories);

        if (req.getImages() != null) {
            List<String> images = new ArrayList<>();
            for (String url : req.getImages()) {
                if (url != null && !url.isBlank()) {
                    images.add(url.trim());
                }
            }
            p.getImages().clear();
            p.getImages().addAll(images);
        }

        syncVariants(p, req);
    }

    /**
     * Met a jour les variantes (pointures) par valeur. Une variante absente de la requete n'est pas supprimee
     * (elle peut figurer dans d'anciennes commandes) : son stock passe a 0.
     */
    private void syncVariants(Product p, ProductRequest req) {
        List<VariantRequest> wanted = req.getVariants() == null ? List.of() : req.getVariants();
        if (wanted.isEmpty()) {
            if (p.getVariants().isEmpty()) {
                p.setStock(req.getStock() == null ? 0 : req.getStock());
            }
            return;
        }

        Set<String> seen = new HashSet<>();
        for (VariantRequest vr : wanted) {
            String attribute = vr.getAttribute() == null || vr.getAttribute().isBlank() ? DEFAULT_ATTRIBUTE : vr.getAttribute().trim();
            String value = vr.getValue().trim();
            seen.add(attribute.toLowerCase() + "|" + value.toLowerCase());

            ProductVariant variant = p.getVariants().stream()
                    .filter(v -> v.getAttribute().equalsIgnoreCase(attribute) && v.getVariantValue().equalsIgnoreCase(value))
                    .findFirst().orElse(null);
            if (variant == null) {
                variant = new ProductVariant();
                variant.setProduct(p);
                variant.setAttribute(attribute);
                variant.setVariantValue(value);
                p.getVariants().add(variant);
            }
            variant.setExtraStock(vr.getStock() == null ? 0 : vr.getStock());
            variant.setPriceDelta(vr.getPriceDelta() == null ? BigDecimal.ZERO : vr.getPriceDelta());
        }
        for (ProductVariant v : p.getVariants()) {
            if (!seen.contains(v.getAttribute().toLowerCase() + "|" + v.getVariantValue().toLowerCase())) {
                v.setExtraStock(0);
            }
        }
        p.recomputeStockFromVariants();
    }
}
