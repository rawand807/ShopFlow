package com.shopflow.backend.web;

import com.shopflow.backend.security.AppUserDetails;
import com.shopflow.backend.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class CartWebController {

    private final CartService cartService;

    @GetMapping("/cart")
    public String cart(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("cart", cartService.get(me.getId()));
        return "cart/cart";
    }

    @PostMapping("/cart/add")
    public String add(@RequestParam("productId") Long productId,
                      @RequestParam(name = "variantId", required = false) Long variantId,
                      @RequestParam(name = "quantity", defaultValue = "1") int quantity,
                      @AuthenticationPrincipal AppUserDetails me, RedirectAttributes ra) {
        cartService.addItem(me.getId(), productId, variantId, quantity);
        ra.addFlashAttribute("success", "Ajouté au panier.");
        ra.addFlashAttribute("cartLink", true);
        return "redirect:/products/" + productId;
    }

    @PostMapping("/cart/items/{id}/quantity")
    public String quantity(@PathVariable("id") Long id, @RequestParam("quantity") int quantity,
                           @AuthenticationPrincipal AppUserDetails me) {
        cartService.updateItem(me.getId(), id, quantity);
        return "redirect:/cart";
    }

    @PostMapping("/cart/items/{id}/remove")
    public String remove(@PathVariable("id") Long id, @AuthenticationPrincipal AppUserDetails me) {
        cartService.removeItem(me.getId(), id);
        return "redirect:/cart";
    }

    @PostMapping("/cart/coupon")
    public String applyCoupon(@RequestParam("code") String code, @AuthenticationPrincipal AppUserDetails me,
                              RedirectAttributes ra) {
        cartService.applyCoupon(me.getId(), code);
        ra.addFlashAttribute("success", "Code promo appliqué.");
        return "redirect:/cart";
    }

    @PostMapping("/cart/coupon/remove")
    public String removeCoupon(@AuthenticationPrincipal AppUserDetails me) {
        cartService.removeCoupon(me.getId());
        return "redirect:/cart";
    }
}
