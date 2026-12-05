package com.shopflow.backend.service;

import com.shopflow.backend.dto.PageResponse;
import com.shopflow.backend.dto.ReviewDto;
import com.shopflow.backend.dto.ReviewRequest;
import com.shopflow.backend.entity.OrderStatus;
import com.shopflow.backend.entity.Product;
import com.shopflow.backend.entity.Review;
import com.shopflow.backend.exception.BusinessException;
import com.shopflow.backend.exception.ConflictException;
import com.shopflow.backend.exception.ResourceNotFoundException;
import com.shopflow.backend.mapper.CatalogMapper;
import com.shopflow.backend.repository.OrderRepository;
import com.shopflow.backend.repository.ProductRepository;
import com.shopflow.backend.repository.ReviewRepository;
import com.shopflow.backend.repository.SellerProfileRepository;
import com.shopflow.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Avis clients : achat verifie, moderation par l'admin, note moyenne recalculee automatiquement. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final SellerProfileRepository sellerProfileRepository;
    private final CatalogMapper mapper;

    /** Le client doit avoir recu le produit (commande DELIVERED) et ne l'avoir pas deja note. */
    public boolean canReview(Long userId, Long productId) {
        return hasReceived(userId, productId) && !reviewRepository.existsByCustomerIdAndProductId(userId, productId);
    }

    @Transactional
    public ReviewDto add(Long userId, ReviewRequest req) {
        Product product = productRepository.findById(req.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Produit introuvable"));
        if (!hasReceived(userId, product.getId())) {
            throw new BusinessException("Vous ne pouvez noter que les produits que vous avez reçus");
        }
        if (reviewRepository.existsByCustomerIdAndProductId(userId, product.getId())) {
            throw new ConflictException("Vous avez déjà donné votre avis sur ce produit");
        }
        Review review = new Review();
        review.setCustomer(userRepository.getReferenceById(userId));
        review.setProduct(product);
        review.setRating(req.getRating());
        review.setComment(req.getComment() == null ? null : req.getComment().trim());
        review.setApproved(false);
        return mapper.toReview(reviewRepository.save(review));
    }

    public PageResponse<ReviewDto> forProduct(Long productId, Pageable pageable) {
        return PageResponse.from(reviewRepository.findByProductIdAndApprovedTrue(productId, pageable).map(mapper::toReview));
    }

    public PageResponse<ReviewDto> pending(Pageable pageable) {
        return PageResponse.from(reviewRepository.findByApprovedFalse(pageable).map(mapper::toReview));
    }

    public PageResponse<ReviewDto> mine(Long userId, Pageable pageable) {
        return PageResponse.from(reviewRepository.findByCustomerId(userId, pageable).map(mapper::toReview));
    }

    @Transactional
    public ReviewDto approve(Long id) {
        Review review = find(id);
        review.setApproved(true);
        reviewRepository.flush();
        recalculate(review.getProduct());
        return mapper.toReview(review);
    }

    @Transactional
    public void delete(Long id) {
        Review review = find(id);
        Product product = review.getProduct();
        reviewRepository.delete(review);
        reviewRepository.flush();
        recalculate(product);
    }

    /** Recalcule la note moyenne du produit (avis approuves) et celle de la boutique. */
    @Transactional
    public void recalculate(Product product) {
        List<Object[]> rows = reviewRepository.ratingStats(product.getId());
        double avg = 0;
        int count = 0;
        if (!rows.isEmpty() && rows.get(0)[0] != null) {
            avg = ((Number) rows.get(0)[0]).doubleValue();
            count = ((Number) rows.get(0)[1]).intValue();
        }
        product.setAverageRating(BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP).doubleValue());
        product.setReviewCount(count);

        Long sellerId = product.getSeller().getId();
        Double sellerAvg = reviewRepository.averageForSeller(sellerId);
        sellerProfileRepository.findByUserId(sellerId).ifPresent(profile ->
                profile.setRating(sellerAvg == null ? 0.0
                        : BigDecimal.valueOf(sellerAvg).setScale(1, RoundingMode.HALF_UP).doubleValue()));
    }

    private boolean hasReceived(Long userId, Long productId) {
        return orderRepository.existsByCustomerIdAndStatusAndItemsProductId(userId, OrderStatus.DELIVERED, productId);
    }

    private Review find(Long id) {
        return reviewRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Avis introuvable"));
    }
}
