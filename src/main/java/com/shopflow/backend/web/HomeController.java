package com.shopflow.backend.web;

import com.shopflow.backend.dto.CategoryDto;
import com.shopflow.backend.dto.ProductFilter;
import com.shopflow.backend.dto.ProductSummaryDto;
import com.shopflow.backend.service.CategoryService;
import com.shopflow.backend.service.ProductService;
import com.shopflow.backend.util.CatalogSort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.ArrayList;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private final ProductService productService;
    private final CategoryService categoryService;

    @GetMapping("/")
    public String home(Model model) {
        List<CategoryTile> tiles = new ArrayList<>();
        for (CategoryDto root : categoryService.tree()) {
            List<ProductSummaryDto> best = productService
                    .search(new ProductFilter(), root.getId(), PageRequest.of(0, 1, CatalogSort.of("popular")))
                    .getContent();
            tiles.add(new CategoryTile(root, best.isEmpty() ? null : best.get(0).getImage()));
        }
        model.addAttribute("tiles", tiles);
        model.addAttribute("bestSellers", productService.topSelling(8));
        model.addAttribute("newArrivals", productService.newest(8));
        model.addAttribute("promos", productService.onSale(4));
        return "home";
    }
}
