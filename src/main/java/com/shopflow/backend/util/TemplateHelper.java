package com.shopflow.backend.util;

import com.shopflow.backend.config.ShopFlowProperties;
import com.shopflow.backend.entity.OrderStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Utilitaires de formatage exposes aux templates Thymeleaf : ${@fmt.money(x)}. */
@Component("fmt")
@RequiredArgsConstructor
public class TemplateHelper {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.FRENCH);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm", Locale.FRENCH);
    private static final DateTimeFormatter INPUT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private final ShopFlowProperties props;

    /** 1234.5 -> "1 234,50 €" */
    public String money(BigDecimal value) {
        if (value == null) {
            return "";
        }
        DecimalFormat df = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.FRANCE));
        return df.format(value) + "\u00A0" + props.getCurrency();
    }

    public String date(LocalDateTime value) {
        return value == null ? "" : DATE.format(value);
    }

    public String dateTime(LocalDateTime value) {
        return value == null ? "" : DATE_TIME.format(value);
    }

    /** Valeur pour un champ <input type="datetime-local">. */
    public String inputDateTime(LocalDateTime value) {
        return value == null ? "" : INPUT.format(value);
    }

    /** Une decimale, virgule francaise : 4.3 -> "4,3". */
    public String rating(double value) {
        return String.format(Locale.FRANCE, "%.1f", value);
    }

    /** Classe CSS du badge de statut : PAID -> "status-paid". */
    public String statusClass(OrderStatus status) {
        return "status-" + status.name().toLowerCase(Locale.ROOT);
    }

    /** Premieres lettres d'un nom, pour les pastilles : "Maison Verdier" -> "MV". */
    public String initials(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }
        StringBuilder sb = new StringBuilder();
        for (String part : name.trim().split("\\s+")) {
            if (!part.isEmpty() && sb.length() < 2) {
                sb.append(Character.toUpperCase(part.charAt(0)));
            }
        }
        return sb.toString();
    }

    /** Les etapes du parcours normal d'une commande (hors annulation), pour la frise de suivi. */
    public List<OrderStatus> steps() {
        return List.of(OrderStatus.PENDING, OrderStatus.PAID, OrderStatus.PROCESSING,
                OrderStatus.SHIPPED, OrderStatus.DELIVERED);
    }

    /** Numeros de pages a afficher autour de la page courante (fenetre de 5). */
    public List<Integer> window(int page, int totalPages) {
        List<Integer> pages = new ArrayList<>();
        int from = Math.max(0, page - 2);
        int to = Math.min(totalPages - 1, page + 2);
        for (int i = from; i <= to; i++) {
            pages.add(i);
        }
        return pages;
    }
}
