# ShopFlow – Online Shoe Store

Spring Boot 3 project: **JWT-secured REST API** + **Thymeleaf web interface**, running on the same server.

| Layer | Technologies |
|---|---|
| Backend | Java 17+, Spring Boot 3.5, Spring MVC, Spring Data JPA (JPQL, Specifications, Pageable), Jakarta Validation, Lombok |
| Security | Spring Security 6: JWT access + refresh tokens (API) · session + CSRF (web interface) · role-based `@PreAuthorize` |
| Database | In-memory H2 (default) or PostgreSQL (`postgres` profile) |
| Documentation | Springdoc OpenAPI → Swagger UI at `/swagger-ui` |
| Frontend | Thymeleaf + native CSS/JS (no JavaScript framework) |
| Testing | JUnit 5, Mockito, AssertJ |

## Running the Project

Prerequisites: **JDK 17 or 21** and **Maven 3.9+** (or an IDE such as STS / IntelliJ).

```bash
mvn spring-boot:run
```

Then open:

| URL | Content |
|---|---|
| http://localhost:8080 | Store (Thymeleaf interface) |
| http://localhost:8080/swagger-ui | Interactive API documentation |
| http://localhost:8080/h2-console | H2 Console – JDBC URL `jdbc:h2:mem:shopflow`, username `sa`, empty password |

On the first startup, **324 shoes** (33 types, sizes, and stock quantities), 3 stores, customers, coupons, reviews, and demo orders are automatically loaded.

### Demo Accounts

| Role | Email | Password |
|---|---|---|
| Administrator | `admin@shopflow.com` | `Admin@123` |
| Seller | `seller@shopflow.com` (store *Maison Verdier*) | `Seller@123` |
| Customer | `customer@shopflow.com` (orders with all statuses) | `Customer@123` |
| Other customers | `client1@shopflow.com` … `client5@shopflow.com` | `Customer@123` |

Other sellers: `urban.stride@shopflow.com`, `atelier.nord@shopflow.com` (same seller password).

Promo codes: `WELCOME10` (-10%), `ETE15` (-15%), `MOINS20` (-€20), `EXPIRE5` (expired, for testing error handling).

### PostgreSQL

```bash
# Create the database: createdb shopflow
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
# Variables: DB_URL, DB_USER, DB_PASSWORD, JWT_SECRET
```

### Tests

```bash
mvn test
```

## Demo Workflow

1. **Home page** → select a shoe size using the size selector (e.g., 42) → the catalog displays only models still in stock in size 42.
2. **Product page** → select a size → *Add to Cart* (stock is checked) → **Cart** → apply the `WELCOME10` code.
3. **Checkout** → enter an address → *Pay* (simulation) → confirmation with an order-tracking timeline.
4. Log in as a **seller** → *Received Orders* → change the order status to *Processing*, then *Shipped*, then *Delivered*.
5. Return to the **customer** account: the order displays an “Updated” badge, and a review can be submitted for the delivered product.
6. **Admin**: moderate the review → the product's average rating is recalculated; manage the dashboard, coupons, categories, and users.
7. **Swagger / Postman**: perform the same workflow through the API (`/api/auth/login`, then *Authorize*).

## Architecture

```text
com.shopflow.backend
├── config/       SecurityConfig (2 filter chains), WebConfig, OpenApiConfig, ShopFlowProperties
├── security/     JwtUtil, JwtAuthenticationFilter, AppUserDetails, 401/403 JSON handlers
├── entity/       JPA entities (User, Product, ProductVariant, Order, Cart, Coupon, Review…)
├── repository/   Spring Data JPA + ProductSpecifications (dynamic filters)
├── service/      Transactional business logic (Order, Cart, Pricing, Coupon, Review…)
├── mapper/       Entity -> DTO (entities are never exposed)
├── dto/          Separate request / response objects
├── controller/   REST API (/api/**) + GlobalExceptionHandler
├── web/          Thymeleaf controllers (pages) + WebAdvice (menu, cart, errors)
├── seed/         DataInitializer (demo data)
└── util/         TemplateHelper (formatting), CatalogSort
```

**Two security filter chains:**
- `/api/**`: stateless, `Authorization: Bearer <access_token>`, JSON errors, CSRF disabled.
  A refresh token is rejected when used as an access token; it is stored in the database so it can be revoked (logout, rotation on every refresh).
- All other routes: login form, session, CSRF protection, role-based redirection.

**Main Business Rules**
- Persistent cart stored in the database; stock is checked on every addition and at checkout (optimistic locking with `@Version`).
- Discounts: `PERCENT` or `FIXED` coupons (never exceeding the subtotal); €5.99 shipping, free on orders over €150 (`application.properties`).
- Order statuses: `PENDING → PAID → PROCESSING → SHIPPED → DELIVERED`. Cancellation is allowed only in `PENDING` or `PAID`, with stock restoration and simulated refund.
- A seller can only see their own items in a multi-seller order and cannot pay for or cancel the order.
- Reviews: only for a **delivered** product, one per customer, published after admin moderation.
- Order number format: `ORD-YYYY-NNNNN`.

## REST Endpoints

Excerpt – see Swagger or `shopflow.postman_collection.json` for the complete list.

`/api/auth` register · login · refresh · logout · forgot-password · reset-password

`/api/products` filtered/paginated list · `/{id}` · `/search` · `/top-selling` · POST/PUT/DELETE

`/api/categories` tree · POST/PUT/DELETE (admin)

`/api/cart` + `/items` + `/coupon` · `/api/addresses`

`/api/orders` POST · `/my` · `/{id}` · `/{id}/pay` · `/{id}/status` · `/{id}/cancel` · `/seller` · admin list

`/api/reviews` POST · `/product/{id}` · `/pending` · `/{id}/approve`

`/api/dashboard/admin|seller|customer` · `/api/coupons` · `/api/admin/users` · `/api/seller/profile` · `/api/upload/image`

## Notes

- Password-reset emails are **simulated**: the link is displayed in the server console.
- Uploaded images are stored in `./uploads`; catalog images are located in `static/images/catalog`.
- In production: set `JWT_SECRET`, disable the H2 console, and set `spring.thymeleaf.cache=true` (already configured in the `postgres` profile).
