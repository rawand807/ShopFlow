package com.shopflow.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "addresses")
@Getter
@Setter
@NoArgsConstructor
public class Address {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** Nom court : "Maison", "Bureau"... */
    private String label;

    @Column(nullable = false)
    private String street;

    @Column(nullable = false)
    private String city;

    @Column(nullable = false, length = 20)
    private String zipCode;

    @Column(nullable = false)
    private String country;

    private boolean defaultAddress;

    /** Adresse sur une ligne, copiee dans la commande au moment de l'achat. */
    public String toSingleLine() {
        return street + ", " + zipCode + " " + city + ", " + country;
    }
}
