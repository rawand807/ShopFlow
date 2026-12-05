package com.shopflow.backend.web;

import com.shopflow.backend.dto.ForgotPasswordRequest;
import com.shopflow.backend.dto.RegisterRequest;
import com.shopflow.backend.dto.ResetPasswordRequest;
import com.shopflow.backend.exception.BusinessException;
import com.shopflow.backend.exception.ConflictException;
import com.shopflow.backend.service.AuthService;
import com.shopflow.backend.service.PasswordResetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class AuthWebController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;

    @GetMapping("/login")
    public String login(Authentication auth) {
        return isLoggedIn(auth) ? "redirect:/" : "auth/login";
    }

    // ---------- inscription ----------
    @GetMapping("/register")
    public String registerForm(Authentication auth, Model model,
                               @RequestParam(name = "role", required = false) String role) {
        if (isLoggedIn(auth)) {
            return "redirect:/";
        }
        RegisterRequest form = new RegisterRequest();
        if ("SELLER".equalsIgnoreCase(role)) {
            form.setRole("SELLER");
        }
        model.addAttribute("form", form);
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegisterRequest form, BindingResult br,
                           RedirectAttributes ra) {
        if (form.getPassword() != null && !form.getPassword().equals(form.getConfirmPassword())) {
            br.rejectValue("confirmPassword", "mismatch", "Les mots de passe ne correspondent pas");
        }
        if (br.hasErrors()) {
            return "auth/register";
        }
        try {
            authService.register(form);
        } catch (ConflictException e) {
            br.rejectValue("email", "duplicate", e.getMessage());
            return "auth/register";
        } catch (BusinessException e) {
            br.reject("register", e.getMessage());
            return "auth/register";
        }
        ra.addFlashAttribute("success", "Votre compte est créé. Connectez-vous pour continuer.");
        return "redirect:/login";
    }

    // ---------- mot de passe oublie ----------
    @GetMapping("/forgot-password")
    public String forgotForm(Model model) {
        model.addAttribute("form", new ForgotPasswordRequest());
        return "auth/forgot";
    }

    @PostMapping("/forgot-password")
    public String forgot(@Valid @ModelAttribute("form") ForgotPasswordRequest form, BindingResult br,
                         RedirectAttributes ra) {
        if (br.hasErrors()) {
            return "auth/forgot";
        }
        passwordResetService.requestReset(form.getEmail());
        ra.addFlashAttribute("success",
                "Si un compte existe avec cette adresse, un lien de réinitialisation vient d'être envoyé "
                        + "(en démonstration, il s'affiche dans la console du serveur).");
        return "redirect:/forgot-password";
    }

    @GetMapping("/reset-password")
    public String resetForm(@RequestParam("token") String token, Model model) {
        boolean valid = passwordResetService.isValid(token);
        ResetPasswordRequest form = new ResetPasswordRequest();
        form.setToken(token);
        model.addAttribute("form", form);
        model.addAttribute("tokenValid", valid);
        return "auth/reset";
    }

    @PostMapping("/reset-password")
    public String reset(@Valid @ModelAttribute("form") ResetPasswordRequest form, BindingResult br,
                        Model model, RedirectAttributes ra) {
        model.addAttribute("tokenValid", true);
        if (form.getNewPassword() != null && !form.getNewPassword().equals(form.getConfirmPassword())) {
            br.rejectValue("confirmPassword", "mismatch", "Les mots de passe ne correspondent pas");
        }
        if (br.hasErrors()) {
            return "auth/reset";
        }
        try {
            passwordResetService.reset(form.getToken(), form.getNewPassword());
        } catch (BusinessException e) {
            model.addAttribute("tokenValid", false);
            return "auth/reset";
        }
        ra.addFlashAttribute("success", "Mot de passe modifié. Vous pouvez vous connecter.");
        return "redirect:/login";
    }

    private boolean isLoggedIn(Authentication auth) {
        return auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken);
    }
}
