package com.shopflow.backend.web;

import com.shopflow.backend.dto.AddressRequest;
import com.shopflow.backend.dto.CartDto;
import com.shopflow.backend.dto.OrderDto;
import com.shopflow.backend.entity.Role;
import com.shopflow.backend.exception.BusinessException;
import com.shopflow.backend.security.AppUserDetails;
import com.shopflow.backend.service.AddressService;
import com.shopflow.backend.service.CartService;
import com.shopflow.backend.service.OrderService;
import com.shopflow.backend.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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

/** Tunnel de commande : adresse -> recapitulatif et paiement simule -> confirmation. */
@Controller
@RequiredArgsConstructor
public class CheckoutController {

    private final CartService cartService;
    private final AddressService addressService;
    private final OrderService orderService;
    private final PaymentService paymentService;

    @GetMapping("/checkout")
    public String checkout(@AuthenticationPrincipal AppUserDetails me, Model model, RedirectAttributes ra) {
        CartDto cart = cartService.get(me.getId());
        if (cart.getItems().isEmpty()) {
            ra.addFlashAttribute("error", "Votre panier est vide.");
            return "redirect:/cart";
        }
        model.addAttribute("cart", cart);
        model.addAttribute("addresses", addressService.list(me.getId()));
        if (!model.containsAttribute("addressForm")) {
            AddressRequest form = new AddressRequest();
            form.setCountry("France");
            model.addAttribute("addressForm", form);
        }
        return "checkout/checkout";
    }

    /** Ajout d'une adresse depuis le tunnel de commande. */
    @PostMapping("/checkout/address")
    public String addAddress(@Valid @ModelAttribute("addressForm") AddressRequest form, BindingResult br,
                             @AuthenticationPrincipal AppUserDetails me, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            model.addAttribute("cart", cartService.get(me.getId()));
            model.addAttribute("addresses", addressService.list(me.getId()));
            model.addAttribute("addressFormInvalid", true);
            return "checkout/checkout";
        }
        addressService.create(me.getId(), form);
        ra.addFlashAttribute("success", "Adresse ajoutée.");
        return "redirect:/checkout";
    }

    @PostMapping("/checkout")
    public String placeOrder(@RequestParam(name = "addressId", required = false) Long addressId,
                             @RequestParam(name = "action", defaultValue = "pay") String action,
                             @AuthenticationPrincipal AppUserDetails me, RedirectAttributes ra) {
        if (addressId == null) {
            throw new BusinessException("Choisissez une adresse de livraison");
        }
        OrderDto order = orderService.create(me.getId(), addressId);
        if ("pay".equals(action)) {
            paymentService.pay(order.getId(), me.getId());
        }
        return "redirect:/checkout/confirmation/" + order.getId();
    }

    @GetMapping("/checkout/confirmation/{id}")
    public String confirmation(@PathVariable("id") Long id, @AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("order", orderService.getForActor(id, me.getId(), Role.CUSTOMER));
        return "checkout/confirmation";
    }
}
