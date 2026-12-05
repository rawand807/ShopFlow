package com.shopflow.backend.web;

import com.shopflow.backend.dto.AddressRequest;
import com.shopflow.backend.entity.Role;
import com.shopflow.backend.security.AppUserDetails;
import com.shopflow.backend.service.AddressService;
import com.shopflow.backend.service.DashboardService;
import com.shopflow.backend.service.OrderService;
import com.shopflow.backend.service.PaymentService;
import com.shopflow.backend.service.ReviewService;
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

/** Espace client : tableau de bord, commandes, adresses, avis. */
@Controller
@RequiredArgsConstructor
public class AccountController {

    private static final Sort RECENT_ORDERS = Sort.by(Sort.Direction.DESC, "orderDate");
    private static final Sort RECENT_REVIEWS = Sort.by(Sort.Direction.DESC, "createdAt");

    private final DashboardService dashboardService;
    private final OrderService orderService;
    private final PaymentService paymentService;
    private final AddressService addressService;
    private final ReviewService reviewService;

    @GetMapping("/account")
    public String dashboard(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("dash", dashboardService.customer(me.getId()));
        model.addAttribute("fullName", me.getFullName());
        return "account/dashboard";
    }

    // ---------- commandes ----------
    @GetMapping("/account/orders")
    public String orders(@RequestParam(name = "page", defaultValue = "0") int page,
                         @AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("result", orderService.myOrders(me.getId(), WebSupport.page(page, 8, RECENT_ORDERS)));
        model.addAttribute("pageUrl", "/account/orders?page=");
        return "account/orders";
    }

    @GetMapping("/account/orders/{id}")
    public String orderDetail(@PathVariable("id") Long id, @AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("order", orderService.getForActor(id, me.getId(), Role.CUSTOMER));
        model.addAttribute("mode", "customer");
        model.addAttribute("backUrl", "/account/orders");
        model.addAttribute("statusAction", null);
        return "orders/detail";
    }

    @PostMapping("/account/orders/{id}/cancel")
    public String cancel(@PathVariable("id") Long id, @AuthenticationPrincipal AppUserDetails me, RedirectAttributes ra) {
        var order = orderService.cancel(id, me.getId());
        ra.addFlashAttribute("success", order.isRefunded()
                ? "Commande annulée. Le remboursement a été simulé et le stock remis à jour."
                : "Commande annulée.");
        return "redirect:/account/orders/" + id;
    }

    @PostMapping("/account/orders/{id}/pay")
    public String pay(@PathVariable("id") Long id, @AuthenticationPrincipal AppUserDetails me, RedirectAttributes ra) {
        paymentService.pay(id, me.getId());
        ra.addFlashAttribute("success", "Paiement simulé : votre commande est payée.");
        return "redirect:/account/orders/" + id;
    }

    // ---------- adresses ----------
    @GetMapping("/account/addresses")
    public String addresses(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("addresses", addressService.list(me.getId()));
        if (!model.containsAttribute("addressForm")) {
            AddressRequest form = new AddressRequest();
            form.setCountry("France");
            model.addAttribute("addressForm", form);
        }
        return "account/addresses";
    }

    @PostMapping("/account/addresses")
    public String createAddress(@Valid @ModelAttribute("addressForm") AddressRequest form, BindingResult br,
                                @AuthenticationPrincipal AppUserDetails me, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            model.addAttribute("addresses", addressService.list(me.getId()));
            return "account/addresses";
        }
        addressService.create(me.getId(), form);
        ra.addFlashAttribute("success", "Adresse ajoutée.");
        return "redirect:/account/addresses";
    }

    @PostMapping("/account/addresses/{id}/default")
    public String makeDefault(@PathVariable("id") Long id, @AuthenticationPrincipal AppUserDetails me, RedirectAttributes ra) {
        addressService.setDefault(me.getId(), id);
        ra.addFlashAttribute("success", "Adresse principale mise à jour.");
        return "redirect:/account/addresses";
    }

    @PostMapping("/account/addresses/{id}/delete")
    public String deleteAddress(@PathVariable("id") Long id, @AuthenticationPrincipal AppUserDetails me, RedirectAttributes ra) {
        addressService.delete(me.getId(), id);
        ra.addFlashAttribute("success", "Adresse supprimée.");
        return "redirect:/account/addresses";
    }

    // ---------- avis ----------
    @GetMapping("/account/reviews")
    public String reviews(@RequestParam(name = "page", defaultValue = "0") int page,
                          @AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("result", reviewService.mine(me.getId(), WebSupport.page(page, 10, RECENT_REVIEWS)));
        model.addAttribute("pageUrl", "/account/reviews?page=");
        return "account/reviews";
    }
}
