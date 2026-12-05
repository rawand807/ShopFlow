package com.shopflow.backend.web;

import com.shopflow.backend.dto.CategoryRequest;
import com.shopflow.backend.dto.CouponRequest;
import com.shopflow.backend.entity.OrderStatus;
import com.shopflow.backend.entity.Role;
import com.shopflow.backend.security.AppUserDetails;
import com.shopflow.backend.service.CategoryService;
import com.shopflow.backend.service.CouponService;
import com.shopflow.backend.service.DashboardService;
import com.shopflow.backend.service.OrderService;
import com.shopflow.backend.service.ReviewService;
import com.shopflow.backend.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Administration : statistiques, utilisateurs, categories, coupons, moderation des avis, commandes. */
@Controller
@RequiredArgsConstructor
public class AdminWebController {

    private static final Sort NEWEST_USERS = Sort.by(Sort.Direction.DESC, "createdAt");
    private static final Sort RECENT_ORDERS = Sort.by(Sort.Direction.DESC, "orderDate");
    private static final Sort OLDEST_REVIEWS = Sort.by(Sort.Direction.ASC, "createdAt");

    private final DashboardService dashboardService;
    private final UserService userService;
    private final CategoryService categoryService;
    private final CouponService couponService;
    private final ReviewService reviewService;
    private final OrderService orderService;

    @GetMapping("/admin")
    public String dashboard(Model model) {
        model.addAttribute("dash", dashboardService.admin());
        return "admin/dashboard";
    }

    // ---------- utilisateurs ----------
    @GetMapping("/admin/users")
    public String users(@RequestParam(name = "page", defaultValue = "0") int page, Model model) {
        model.addAttribute("result", userService.list(WebSupport.page(page, 15, NEWEST_USERS)));
        model.addAttribute("pageUrl", "/admin/users?page=");
        return "admin/users";
    }

    @PostMapping("/admin/users/{id}/status")
    public String setUserStatus(@PathVariable("id") Long id, @RequestParam("active") boolean active,
                                @AuthenticationPrincipal AppUserDetails me, RedirectAttributes ra) {
        userService.setActive(id, active, me.getId());
        ra.addFlashAttribute("success", active ? "Compte activé." : "Compte désactivé.");
        return "redirect:/admin/users";
    }

    // ---------- categories ----------
    @GetMapping("/admin/categories")
    public String categories(Model model) {
        model.addAttribute("categories", categoryService.flat());
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new CategoryRequest());
        }
        return "admin/categories";
    }

    @PostMapping("/admin/categories")
    public String createCategory(@Valid @ModelAttribute("form") CategoryRequest form, BindingResult br,
                                 Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            model.addAttribute("categories", categoryService.flat());
            return "admin/categories";
        }
        categoryService.create(form);
        ra.addFlashAttribute("success", "Catégorie créée.");
        return "redirect:/admin/categories";
    }

    @PostMapping("/admin/categories/{id}")
    public String updateCategory(@PathVariable("id") Long id, @Valid @ModelAttribute("editForm") CategoryRequest form,
                                 BindingResult br, RedirectAttributes ra) {
        if (br.hasErrors()) {
            ra.addFlashAttribute("error", WebSupport.firstError(br));
            return "redirect:/admin/categories";
        }
        categoryService.update(id, form);
        ra.addFlashAttribute("success", "Catégorie modifiée.");
        return "redirect:/admin/categories";
    }

    @PostMapping("/admin/categories/{id}/delete")
    public String deleteCategory(@PathVariable("id") Long id, RedirectAttributes ra) {
        categoryService.delete(id);
        ra.addFlashAttribute("success", "Catégorie supprimée.");
        return "redirect:/admin/categories";
    }

    // ---------- coupons ----------
    @GetMapping("/admin/coupons")
    public String coupons(Model model) {
        model.addAttribute("coupons", couponService.list());
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new CouponRequest());
        }
        return "admin/coupons";
    }

    @PostMapping("/admin/coupons")
    public String createCoupon(@Valid @ModelAttribute("form") CouponRequest form, BindingResult br,
                               Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            model.addAttribute("coupons", couponService.list());
            return "admin/coupons";
        }
        couponService.create(form);
        ra.addFlashAttribute("success", "Coupon créé.");
        return "redirect:/admin/coupons";
    }

    @PostMapping("/admin/coupons/{id}/status")
    public String couponStatus(@PathVariable("id") Long id, @RequestParam("active") boolean active, RedirectAttributes ra) {
        couponService.setActive(id, active);
        ra.addFlashAttribute("success", active ? "Coupon activé." : "Coupon désactivé.");
        return "redirect:/admin/coupons";
    }

    @PostMapping("/admin/coupons/{id}/delete")
    public String deleteCoupon(@PathVariable("id") Long id, RedirectAttributes ra) {
        couponService.delete(id);
        ra.addFlashAttribute("success", "Coupon supprimé.");
        return "redirect:/admin/coupons";
    }

    // ---------- moderation des avis ----------
    @GetMapping("/admin/reviews")
    public String reviews(@RequestParam(name = "page", defaultValue = "0") int page, Model model) {
        model.addAttribute("result", reviewService.pending(WebSupport.page(page, 10, OLDEST_REVIEWS)));
        model.addAttribute("pageUrl", "/admin/reviews?page=");
        return "admin/reviews";
    }

    @PostMapping("/admin/reviews/{id}/approve")
    public String approve(@PathVariable("id") Long id, RedirectAttributes ra) {
        reviewService.approve(id);
        ra.addFlashAttribute("success", "Avis publié.");
        return "redirect:/admin/reviews";
    }

    @PostMapping("/admin/reviews/{id}/delete")
    public String deleteReview(@PathVariable("id") Long id, RedirectAttributes ra) {
        reviewService.delete(id);
        ra.addFlashAttribute("success", "Avis supprimé.");
        return "redirect:/admin/reviews";
    }

    // ---------- commandes ----------
    @GetMapping("/admin/orders")
    public String orders(@RequestParam(name = "status", required = false) OrderStatus status,
                         @RequestParam(name = "page", defaultValue = "0") int page, Model model) {
        model.addAttribute("result", orderService.all(status, WebSupport.page(page, 12, RECENT_ORDERS)));
        model.addAttribute("status", status);
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("pageUrl", "/admin/orders?" + (status != null ? "status=" + status.name() + "&" : "") + "page=");
        return "admin/orders";
    }

    @GetMapping("/admin/orders/{id}")
    public String orderDetail(@PathVariable("id") Long id, @AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("order", orderService.getForActor(id, me.getId(), Role.ADMIN));
        model.addAttribute("mode", "admin");
        model.addAttribute("backUrl", "/admin/orders");
        model.addAttribute("statusAction", "/admin/orders/" + id + "/status");
        return "orders/detail";
    }

    @PostMapping("/admin/orders/{id}/status")
    public String updateStatus(@PathVariable("id") Long id, @RequestParam("status") OrderStatus status,
                               @AuthenticationPrincipal AppUserDetails me, RedirectAttributes ra) {
        orderService.updateStatus(id, status, me.getId(), Role.ADMIN);
        ra.addFlashAttribute("success", "Statut mis à jour : " + status.getLabel() + ".");
        return "redirect:/admin/orders/" + id;
    }
}
