package com.shopflow.backend.web;

import com.shopflow.backend.dto.OrderDto;
import com.shopflow.backend.dto.PageResponse;
import com.shopflow.backend.dto.ProductDetailDto;
import com.shopflow.backend.dto.ProductFilter;
import com.shopflow.backend.dto.ProductRequest;
import com.shopflow.backend.dto.ProductSummaryDto;
import com.shopflow.backend.dto.SellerProfileRequest;
import com.shopflow.backend.dto.VariantDto;
import com.shopflow.backend.dto.VariantRequest;
import com.shopflow.backend.entity.OrderStatus;
import com.shopflow.backend.entity.Role;
import com.shopflow.backend.exception.BusinessException;
import com.shopflow.backend.security.AppUserDetails;
import com.shopflow.backend.service.CategoryService;
import com.shopflow.backend.service.DashboardService;
import com.shopflow.backend.service.FileStorageService;
import com.shopflow.backend.service.OrderService;
import com.shopflow.backend.service.ProductService;
import com.shopflow.backend.service.SellerProfileService;
import com.shopflow.backend.util.CatalogSort;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Espace vendeur (les administrateurs y accedent aussi pour gerer tous les produits). */
@Controller
@RequiredArgsConstructor
public class SellerWebController {

    private static final Sort RECENT_ORDERS = Sort.by(Sort.Direction.DESC, "orderDate");
    private static final int FIRST_SIZE = 35;
    private static final int LAST_SIZE = 47;

    private final DashboardService dashboardService;
    private final ProductService productService;
    private final CategoryService categoryService;
    private final OrderService orderService;
    private final SellerProfileService sellerProfileService;
    private final FileStorageService fileStorageService;

    // ---------- tableau de bord ----------
    @GetMapping("/seller")
    public String dashboard(@AuthenticationPrincipal AppUserDetails me, Model model) {
        if (me.getRole() == Role.ADMIN) {
            return "redirect:/admin";
        }
        model.addAttribute("dash", dashboardService.seller(me.getId()));
        return "seller/dashboard";
    }

    // ---------- produits ----------
    @GetMapping("/seller/products")
    public String products(@RequestParam(name = "q", required = false) String q,
                           @RequestParam(name = "page", defaultValue = "0") int page,
                           @AuthenticationPrincipal AppUserDetails me, Model model) {
        ProductFilter filter = new ProductFilter();
        filter.setActiveOnly(false);
        filter.setQ(StringUtils.hasText(q) ? q.trim() : null);
        if (me.getRole() == Role.SELLER) {
            filter.setSellerId(me.getId());
        }
        PageResponse<ProductSummaryDto> result = productService.search(filter, null,
                WebSupport.page(page, 15, CatalogSort.of("newest")));
        model.addAttribute("result", result);
        model.addAttribute("q", filter.getQ());
        model.addAttribute("pageUrl", "/seller/products?" + (filter.getQ() != null ? "q=" + filter.getQ() + "&" : "") + "page=");
        return "seller/products";
    }

    @GetMapping("/seller/products/new")
    public String newProduct(Model model) {
        fillForm(model, new ProductForm(), Map.of(), List.of(), null);
        return "seller/product-form";
    }

    @GetMapping("/seller/products/{id}/edit")
    public String editProduct(@PathVariable("id") Long id, @AuthenticationPrincipal AppUserDetails me, Model model) {
        ProductDetailDto p = productService.getForManagement(id, me.getId(), me.getRole() == Role.ADMIN);
        ProductForm form = new ProductForm();
        form.setName(p.getName());
        form.setDescription(p.getDescription());
        form.setPrice(p.getPrice());
        form.setPromoPrice(p.getPromoPrice());
        form.setStock(p.getStock());
        form.setActive(p.isActive());
        form.setCategoryIds(p.getCategories().stream().map(c -> c.getId()).toList());
        form.setImageUrls(String.join("\n", p.getImages()));
        Map<String, Integer> stocks = new LinkedHashMap<>();
        for (VariantDto v : p.getVariants()) {
            stocks.put(v.getValue(), v.getStock());
        }
        fillForm(model, form, stocks, p.getImages(), p);
        return "seller/product-form";
    }

    @PostMapping("/seller/products")
    public String create(@Valid @ModelAttribute("form") ProductForm form, BindingResult br,
                         @RequestParam Map<String, String> params,
                         @RequestParam(name = "imageFiles", required = false) List<MultipartFile> files,
                         @AuthenticationPrincipal AppUserDetails me, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            fillForm(model, form, parseSizes(params), splitUrls(form.getImageUrls()), null);
            return "seller/product-form";
        }
        ProductRequest req = toRequest(form, params, files);
        ProductDetailDto saved = productService.create(req, me.getId());
        ra.addFlashAttribute("success", "Produit « " + saved.getName() + " » créé.");
        return "redirect:/seller/products";
    }

    @PostMapping("/seller/products/{id}")
    public String update(@PathVariable("id") Long id, @Valid @ModelAttribute("form") ProductForm form, BindingResult br,
                         @RequestParam Map<String, String> params,
                         @RequestParam(name = "imageFiles", required = false) List<MultipartFile> files,
                         @AuthenticationPrincipal AppUserDetails me, Model model, RedirectAttributes ra) {
        boolean admin = me.getRole() == Role.ADMIN;
        if (br.hasErrors()) {
            ProductDetailDto p = productService.getForManagement(id, me.getId(), admin);
            fillForm(model, form, parseSizes(params), splitUrls(form.getImageUrls()), p);
            return "seller/product-form";
        }
        ProductRequest req = toRequest(form, params, files);
        productService.update(id, req, me.getId(), admin);
        ra.addFlashAttribute("success", "Produit mis à jour.");
        return "redirect:/seller/products";
    }

    @PostMapping("/seller/products/{id}/toggle")
    public String toggle(@PathVariable("id") Long id, @RequestParam("active") boolean active,
                         @AuthenticationPrincipal AppUserDetails me, RedirectAttributes ra) {
        productService.setActive(id, active, me.getId(), me.getRole() == Role.ADMIN);
        ra.addFlashAttribute("success", active ? "Produit réactivé." : "Produit retiré du catalogue.");
        return "redirect:/seller/products";
    }

    // ---------- commandes ----------
    @GetMapping("/seller/orders")
    public String orders(@RequestParam(name = "filter", defaultValue = "all") String filter,
                         @RequestParam(name = "page", defaultValue = "0") int page,
                         @AuthenticationPrincipal AppUserDetails me, Model model) {
        Set<OrderStatus> statuses = switch (filter) {
            case "todo" -> EnumSet.of(OrderStatus.PAID, OrderStatus.PROCESSING);
            case "shipped" -> EnumSet.of(OrderStatus.SHIPPED);
            case "done" -> EnumSet.of(OrderStatus.DELIVERED);
            default -> null;
        };
        PageResponse<OrderDto> result = orderService.sellerOrders(me.getId(), statuses,
                WebSupport.page(page, 10, RECENT_ORDERS));
        model.addAttribute("result", result);
        model.addAttribute("filter", filter);
        model.addAttribute("pageUrl", "/seller/orders?filter=" + filter + "&page=");
        return "seller/orders";
    }

    @GetMapping("/seller/orders/{id}")
    public String orderDetail(@PathVariable("id") Long id, @AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("order", orderService.getForActor(id, me.getId(), Role.SELLER));
        model.addAttribute("mode", "seller");
        model.addAttribute("backUrl", "/seller/orders");
        model.addAttribute("statusAction", "/seller/orders/" + id + "/status");
        return "orders/detail";
    }

    @PostMapping("/seller/orders/{id}/status")
    public String updateStatus(@PathVariable("id") Long id, @RequestParam("status") OrderStatus status,
                               @AuthenticationPrincipal AppUserDetails me, RedirectAttributes ra) {
        orderService.updateStatus(id, status, me.getId(), Role.SELLER);
        ra.addFlashAttribute("success", "Statut mis à jour : " + status.getLabel() + ". Le client sera notifié.");
        return "redirect:/seller/orders/" + id;
    }

    // ---------- profil boutique ----------
    @GetMapping("/seller/profile")
    public String profile(@AuthenticationPrincipal AppUserDetails me, Model model) {
        if (!model.containsAttribute("form")) {
            var p = sellerProfileService.get(me.getId());
            SellerProfileRequest form = new SellerProfileRequest();
            form.setStoreName(p.getStoreName());
            form.setDescription(p.getDescription());
            form.setLogo(p.getLogo());
            model.addAttribute("form", form);
            model.addAttribute("rating", p.getRating());
        }
        return "seller/profile";
    }

    @PostMapping("/seller/profile")
    public String saveProfile(@Valid @ModelAttribute("form") SellerProfileRequest form, BindingResult br,
                              @AuthenticationPrincipal AppUserDetails me, RedirectAttributes ra) {
        if (br.hasErrors()) {
            return "seller/profile";
        }
        sellerProfileService.update(me.getId(), form);
        ra.addFlashAttribute("success", "Boutique mise à jour.");
        return "redirect:/seller/profile";
    }

    // ---------- interne ----------
    private void fillForm(Model model, ProductForm form, Map<String, Integer> stocks, List<String> images, ProductDetailDto product) {
        Map<String, Integer> rows = new LinkedHashMap<>();
        for (int s = FIRST_SIZE; s <= LAST_SIZE; s++) {
            rows.put(String.valueOf(s), stocks.get(String.valueOf(s)));
        }
        // Pointures existantes hors de la plage standard (ex : "41.5") : on les garde visibles.
        stocks.forEach(rows::putIfAbsent);
        List<SizeRow> sizeRows = new ArrayList<>();
        rows.forEach((size, stock) -> sizeRows.add(new SizeRow(size, stock)));

        model.addAttribute("form", form);
        model.addAttribute("sizeRows", sizeRows);
        model.addAttribute("categories", categoryService.flat());
        model.addAttribute("product", product);
        model.addAttribute("previewImages", images);
    }

    /** Lit les champs size_38=5 du formulaire. Une case vide = pointure non proposee. */
    private Map<String, Integer> parseSizes(Map<String, String> params) {
        Map<String, Integer> sizes = new LinkedHashMap<>();
        params.forEach((key, value) -> {
            if (key.startsWith("size_") && StringUtils.hasText(value)) {
                try {
                    int stock = Integer.parseInt(value.trim());
                    if (stock < 0) {
                        throw new BusinessException("Le stock d'une pointure ne peut pas être négatif");
                    }
                    sizes.put(key.substring(5), stock);
                } catch (NumberFormatException e) {
                    throw new BusinessException("Stock invalide pour la pointure " + key.substring(5));
                }
            }
        });
        return sizes;
    }

    private List<String> splitUrls(String text) {
        List<String> urls = new ArrayList<>();
        if (StringUtils.hasText(text)) {
            for (String line : text.split("\\R")) {
                if (StringUtils.hasText(line)) {
                    urls.add(line.trim());
                }
            }
        }
        return urls;
    }

    private ProductRequest toRequest(ProductForm form, Map<String, String> params, List<MultipartFile> files) {
        ProductRequest req = new ProductRequest();
        req.setName(form.getName());
        req.setDescription(form.getDescription());
        req.setPrice(form.getPrice());
        req.setPromoPrice(form.getPromoPrice());
        req.setStock(form.getStock());
        req.setCategoryIds(form.getCategoryIds() == null ? new ArrayList<>() : form.getCategoryIds());
        req.setActive(form.isActive());

        List<String> images = splitUrls(form.getImageUrls());
        if (files != null) {
            for (MultipartFile f : files) {
                if (f != null && !f.isEmpty()) {
                    images.add(fileStorageService.store(f));
                }
            }
        }
        req.setImages(images);

        List<VariantRequest> variants = new ArrayList<>();
        parseSizes(params).forEach((size, stock) -> variants.add(new VariantRequest("Taille", size, stock)));
        req.setVariants(variants);
        return req;
    }
}
