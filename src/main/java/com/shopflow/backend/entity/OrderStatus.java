package com.shopflow.backend.entity;

import java.util.EnumSet;
import java.util.Set;

/**
 * Cycle de vie d'une commande : PENDING -> PAID -> PROCESSING -> SHIPPED -> DELIVERED.
 * Une commande peut etre annulee tant qu'elle est PENDING ou PAID.
 */
public enum OrderStatus {
    PENDING("En attente de paiement"),
    PAID("Payée"),
    PROCESSING("En préparation"),
    SHIPPED("Expédiée"),
    DELIVERED("Livrée"),
    CANCELLED("Annulée");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Statuts autorises apres le statut courant. */
    public Set<OrderStatus> allowedNext() {
        return switch (this) {
            case PENDING -> EnumSet.of(PAID, CANCELLED);
            case PAID -> EnumSet.of(PROCESSING, CANCELLED);
            case PROCESSING -> EnumSet.of(SHIPPED);
            case SHIPPED -> EnumSet.of(DELIVERED);
            case DELIVERED, CANCELLED -> EnumSet.noneOf(OrderStatus.class);
        };
    }

    public boolean canTransitionTo(OrderStatus next) {
        return allowedNext().contains(next);
    }

    public boolean isCancellable() {
        return this == PENDING || this == PAID;
    }

    /** Statuts qui comptent dans le chiffre d'affaires. */
    public static Set<OrderStatus> revenueStatuses() {
        return EnumSet.of(PAID, PROCESSING, SHIPPED, DELIVERED);
    }

    /** Statuts "en cours" (ni livree ni annulee). */
    public static Set<OrderStatus> ongoingStatuses() {
        return EnumSet.of(PENDING, PAID, PROCESSING, SHIPPED);
    }
}
