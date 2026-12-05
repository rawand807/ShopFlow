package com.shopflow.backend.web;

import com.shopflow.backend.config.ShopFlowProperties;
import com.shopflow.backend.dto.CategoryDto;
import com.shopflow.backend.entity.Role;
import com.shopflow.backend.exception.BusinessException;
import com.shopflow.backend.exception.ConflictException;
import com.shopflow.backend.exception.ForbiddenOperationException;
import com.shopflow.backend.exception.ResourceNotFoundException;
import com.shopflow.backend.security.AppUserDetails;
import com.shopflow.backend.service.CartService;
import com.shopflow.backend.service.CategoryService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.support.RequestContextUtils;

import java.net.URI;
import java.util.List;

/**
 * Donnees communes a toutes les pages (menu des categories, compteur du panier)
 * et gestion des erreurs de l'interface : une erreur metier revient sur la page precedente avec un bandeau.
 */
@ControllerAdvice(basePackages = "com.shopflow.backend.web")
@RequiredArgsConstructor
public class WebAdvice {

    private final CategoryService categoryService;
    private final CartService cartService;
    private final ShopFlowProperties props;

    @ModelAttribute("navCategories")
    public List<CategoryDto> navCategories() {
        return categoryService.tree();
    }

    @ModelAttribute("cartCount")
    public Integer cartCount(@AuthenticationPrincipal AppUserDetails me) {
        return me != null && me.getRole() == Role.CUSTOMER ? cartService.itemCount(me.getId()) : 0;
    }

    @ModelAttribute("shopCurrency")
    public String currency() {
        return props.getCurrency();
    }

    // ---------- erreurs ----------

    @ExceptionHandler({BusinessException.class, ConflictException.class, ObjectOptimisticLockingFailureException.class})
    public String businessError(Exception ex, HttpServletRequest request) {
        String message = ex instanceof ObjectOptimisticLockingFailureException
                ? "Le stock a changé entre-temps, veuillez réessayer"
                : ex.getMessage();
        FlashMap flash = RequestContextUtils.getOutputFlashMap(request);
        flash.put("error", message);
        return "redirect:" + backTarget(request);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public String notFound(ResourceNotFoundException ex, Model model, HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        model.addAttribute("message", ex.getMessage());
        return "error/404";
    }

    @ExceptionHandler(ForbiddenOperationException.class)
    public String forbidden(ForbiddenOperationException ex, Model model, HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        model.addAttribute("message", ex.getMessage());
        return "error/403";
    }

    /** Retour sur la page d'ou vient l'utilisateur (chemin uniquement : pas de redirection vers un autre site). */
    private String backTarget(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer != null) {
            try {
                URI uri = URI.create(referer);
                String path = uri.getRawPath();
                if (path != null && path.startsWith("/") && !path.startsWith("//")) {
                    return uri.getRawQuery() == null ? path : path + "?" + uri.getRawQuery();
                }
            } catch (IllegalArgumentException ignored) {
                // Referer illisible : on retombe sur l'accueil
            }
        }
        return "/";
    }
}
