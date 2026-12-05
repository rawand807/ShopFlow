# ShopFlow – boutique de chaussures en ligne

Projet Spring Boot 3 : **API REST sécurisée par JWT** + **interface web Thymeleaf**, sur le même serveur.

| Couche | Technologies |
|---|---|
| Backend | Java 17+, Spring Boot 3.5, Spring MVC, Spring Data JPA (JPQL, Specifications, Pageable), Jakarta Validation, Lombok |
| Sécurité | Spring Security 6 : JWT access + refresh (API) · session + CSRF (interface web) · `@PreAuthorize` par rôle |
| Base de données | H2 en mémoire (par défaut) ou PostgreSQL (profil `postgres`) |
| Documentation | Springdoc OpenAPI → Swagger UI sur `/swagger-ui` |
| Frontend | Thymeleaf + CSS/JS natifs (aucun framework JS) |
| Tests | JUnit 5, Mockito, AssertJ |

## Lancer le projet

Prérequis : **JDK 17 ou 21** et **Maven 3.9+** (ou l'IDE : STS / IntelliJ).

```bash
mvn spring-boot:run
```

Puis ouvrir :

| URL | Contenu |
|---|---|
| http://localhost:8080 | Boutique (interface Thymeleaf) |
| http://localhost:8080/swagger-ui | Documentation interactive de l'API |
| http://localhost:8080/h2-console | Console H2 – JDBC URL `jdbc:h2:mem:shopflow`, utilisateur `sa`, mot de passe vide |

Au premier démarrage, **324 chaussures** (33 types, pointures et stocks), 3 boutiques, des clients, des coupons, des avis et des commandes de démonstration sont chargés automatiquement.

### Comptes de démonstration

| Rôle | Email | Mot de passe |
|---|---|---|
| Administrateur | `admin@shopflow.com` | `Admin@123` |
| Vendeur | `seller@shopflow.com` (boutique *Maison Verdier*) | `Seller@123` |
| Client | `customer@shopflow.com` (commandes à tous les statuts) | `Customer@123` |
| Autres clients | `client1@shopflow.com` … `client5@shopflow.com` | `Customer@123` |

Autres vendeurs : `urban.stride@shopflow.com`, `atelier.nord@shopflow.com` (même mot de passe vendeur).
Codes promo : `WELCOME10` (-10 %), `ETE15` (-15 %), `MOINS20` (-20 €), `EXPIRE5` (expiré, pour tester l'erreur).

### PostgreSQL

```bash
# créer la base : createdb shopflow
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
# variables : DB_URL, DB_USER, DB_PASSWORD, JWT_SECRET
```

### Tests

```bash
mvn test
```

## Parcours à présenter en soutenance

1. **Accueil** → choisir sa pointure sur la règle (ex. 42) → le catalogue ne montre que les modèles encore en stock en 42.
2. **Fiche produit** → pointure → *Ajouter au panier* (le stock est vérifié) → **Panier** → code `WELCOME10`.
3. **Commander** → adresse → *Payer* (simulation) → confirmation avec frise de suivi.
4. Se connecter en **vendeur** → *Commandes reçues* → passer la commande en *En préparation* puis *Expédiée* puis *Livrée*.
5. Retour **client** : badge « Mis à jour » sur la commande, puis avis possible sur le produit livré.
6. **Admin** : modération de l'avis → la note moyenne du produit est recalculée ; tableau de bord, coupons, catégories, utilisateurs.
7. **Swagger / Postman** : même logique via l'API (`/api/auth/login` puis *Authorize*).

## Architecture

```
com.shopflow.backend
├── config/       SecurityConfig (2 chaînes), WebConfig, OpenApiConfig, ShopFlowProperties
├── security/     JwtUtil, JwtAuthenticationFilter, AppUserDetails, handlers 401/403 JSON
├── entity/       Entités JPA (User, Product, ProductVariant, Order, Cart, Coupon, Review…)
├── repository/   Spring Data JPA + ProductSpecifications (filtres dynamiques)
├── service/      Logique métier transactionnelle (Order, Cart, Pricing, Coupon, Review…)
├── mapper/       Entity -> DTO (jamais d'entité exposée)
├── dto/          Requêtes / réponses séparées
├── controller/   API REST  (/api/**)  + GlobalExceptionHandler
├── web/          Contrôleurs Thymeleaf (pages) + WebAdvice (menu, panier, erreurs)
├── seed/         DataInitializer (données de démonstration)
└── util/         TemplateHelper (formatage), CatalogSort
```

**Deux chaînes de sécurité** :
- `/api/**` : stateless, `Authorization: Bearer <access_token>`, erreurs JSON, CSRF désactivé.
  Un refresh token est refusé comme access token ; il est stocké en base pour pouvoir être révoqué (logout, rotation à chaque refresh).
- le reste : formulaire de connexion, session, protection CSRF, redirection selon le rôle.

**Règles métier principales**
- Panier persistant en base ; stock vérifié à chaque ajout et à la commande (verrouillage optimiste `@Version`).
- Remise : coupon `PERCENT` ou `FIXED` (jamais supérieure au sous-total) ; livraison 5,99 € offerte dès 150 € (`application.properties`).
- Statuts : `PENDING → PAID → PROCESSING → SHIPPED → DELIVERED`, annulation seulement en `PENDING`/`PAID` avec remise en stock et remboursement simulé.
- Un vendeur ne voit que ses articles dans une commande multi-vendeurs et ne peut ni payer ni annuler.
- Avis : uniquement sur un produit **livré**, un seul par client, publié après modération admin.
- Numéro de commande `ORD-AAAA-NNNNN`.

## Endpoints REST (extrait – voir Swagger ou `shopflow.postman_collection.json`)

`/api/auth` register · login · refresh · logout · forgot-password · reset-password
`/api/products` liste filtrée/paginée · `/{id}` · `/search` · `/top-selling` · POST/PUT/DELETE
`/api/categories` arbre · POST/PUT/DELETE (admin)
`/api/cart` + `/items` + `/coupon` · `/api/addresses`
`/api/orders` POST · `/my` · `/{id}` · `/{id}/pay` · `/{id}/status` · `/{id}/cancel` · `/seller` · liste admin
`/api/reviews` POST · `/product/{id}` · `/pending` · `/{id}/approve`
`/api/dashboard/admin|seller|customer` · `/api/coupons` · `/api/admin/users` · `/api/seller/profile` · `/api/upload/image`

## Notes

- Les emails (mot de passe oublié) sont **simulés** : le lien est affiché dans la console du serveur.
- Les images téléversées sont enregistrées dans `./uploads` ; les photos du catalogue sont dans `static/images/catalog`.
- En production : définir `JWT_SECRET`, désactiver la console H2 et `spring.thymeleaf.cache=true` (déjà fait par le profil `postgres`).
