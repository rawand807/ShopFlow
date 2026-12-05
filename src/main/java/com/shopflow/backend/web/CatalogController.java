package com.shopflow.backend.web;

import com.shopflow.backend.dto.CategoryDto;
import com.shopflow.backend.dto.PageResponse;
import com.shopflow.backend.dto.ProductDetailDto;
import com.shopflow.backend.dto.ProductFilter;
import com.shopflow.backend.dto.ProductSummaryDto;
import com.shopflow.backend.dto.ReviewRequest;
import com.shopflow.backend.entity.Role;
import com.shopflow.backend.exception.BusinessException;
import com.shopflow.backend.security.AppUserDetails;
import com.shopflow.backend.service.CategoryService;
import com.shopflow.backend.service.ProductService;
import com.shopflow.backend.service.ReviewService;
import com.shopflow.backend.util.CatalogSort;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class CatalogController {

    private static final int PAGE_SIZE = 12;

    private final ProductService productService;
    private final CategoryService categoryService;
    private final ReviewService reviewService;

    @GetMapping("/products")
    public String list(@RequestParam(name = "q", required = false) String q,
                       @RequestParam(name = "category", required = false) Long category,
                       @RequestParam(name = "size", required = false) String size,
                       @RequestParam(name = "minPrice", required = false) BigDecimal minPrice,
                       @RequestParam(name = "maxPrice", required = false) BigDecimal maxPrice,
                       @RequestParam(name = "rating", required = false) Double rating,
                       @RequestParam(name = "promo", required = false) Boolean promo,
                       @RequestParam(name = "sort", defaultValue = "newest") String sort,
                       @RequestParam(name = "page", defaultValue = "0") int page,
                       Model model) {
        ProductFilter filter = new ProductFilter();
        filter.setQ(StringUtils.hasText(q) ? q.trim() : null);
        filter.setSize(StringUtils.hasText(size) ? size.trim() : null);
        filter.setMinPrice(minPrice);
        filter.setMaxPrice(maxPrice);
        filter.setMinRating(rating);
        filter.setOnSale(Boolean.TRUE.equals(promo) ? Boolean.TRUE : null);

        PageResponse<ProductSummaryDto> result = productService.search(filter, category,
                WebSupport.page(page, PAGE_SIZE, CatalogSort.of(sort)));

        // Adresse de base des liens de pagination : tous les filtres actifs, sans "page".
        UriComponentsBuilder b = UriComponentsBuilder.fromPath("/products");
        if (filter.getQ() != null) b.queryParam("q", filter.getQ());
        if (category != null) b.queryParam("category", category);
        if (filter.getSize() != null) b.queryParam("size", filter.getSize());
        if (minPrice != null) b.queryParam("minPrice", minPrice.toPlainString());
        if (maxPrice != null) b.queryParam("maxPrice", maxPrice.toPlainString());
        if (rating != null) b.queryParam("rating", rating.intValue());
        if (filter.getOnSale() != null) b.queryParam("promo", "true");
        if (!"newest".equals(sort)) b.queryParam("sort", sort);
        String base = b.build().encode().toUriString();

        CategoryDto current = category == null ? null : categoryService.get(category);
        model.addAttribute("result", result);
        model.addAttribute("pageUrl", base + (base.contains("?") ? "&" : "?") + "page=");
        model.addAttribute("currentCategory", current);
        model.addAttribute("categoryTree", categoryService.tree());
        model.addAttribute("q", filter.getQ());
        model.addAttribute("categoryId", category);
        model.addAttribute("size", filter.getSize());
        model.addAttribute("minPrice", minPrice);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("rating", rating == null ? 0 : rating.intValue());
        model.addAttribute("promo", filter.getOnSale() != null);
        model.addAttribute("sort", sort);
        return "products/list";
    }

    @GetMapping("/products/{id}")
    public String detail(@PathVariable("id") Long id, @AuthenticationPrincipal AppUserDetails me, Model model) {
        ProductDetailDto product = productService.getPublic(id);
        List<ProductSummaryDto> related = productService.related(id, 4);
        boolean canReview = me != null && me.getRole() == Role.CUSTOMER && reviewService.canReview(me.getId(), id);
        model.addAttribute("product", product);
        model.addAttribute("related", related);
        model.addAttribute("canReview", canReview);
        return "products/detail";
    }

    @PostMapping("/products/{id}/reviews")
    public String addReview(@PathVariable("id") Long id,
                            @RequestParam("rating") int rating,
                            @RequestParam(name = "comment", required = false) String comment,
                            @AuthenticationPrincipal AppUserDetails me,
                            RedirectAttributes ra) {
        if (rating < 1 || rating > 5) {
            throw new BusinessException("Choisissez une note entre 1 et 5");
        }
        ReviewRequest req = new ReviewRequest();
        req.setProductId(id);
        req.setRating(rating);
        req.setComment(comment);
        reviewService.add(me.getId(), req);
        ra.addFlashAttribute("success", "Merci ! Votre avis sera publié après modération.");
        return "redirect:/products/" + id + "#avis";
    }
}
