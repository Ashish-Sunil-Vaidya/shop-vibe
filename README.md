# ShopVibe — Modern Full-Stack E-Commerce Platform

[![Java](https://img.shields.io/badge/Java-27-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1.1-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Angular](https://img.shields.io/badge/Angular-22-DD0031?style=for-the-badge&logo=angular&logoColor=white)](https://angular.dev/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?style=for-the-badge&logo=mysql&logoColor=white)](https://www.mysql.com/)
[![Docker](https://img.shields.io/badge/Docker-Ready-2496ED?style=for-the-badge&logo=docker&logoColor=white)](https://www.docker.com/)

ShopVibe is an enterprise-grade, high-performance E-Commerce platform tailored for the Indian retail ecosystem. Built with a decoupled architecture featuring **Spring Boot 4 (Java 27)** on the backend and **Angular 22 (Signals & Standalone Components)** on the frontend, it delivers robust concurrency management, high-throughput checkout processing, verified customer reviews, merchant inventory management, and an executive business intelligence analytics dashboard.

---

## 🏛️ System Architecture

```mermaid
flowchart TD
    subgraph ClientLayer ["Client Presentation Layer (Port 80 / 4200)"]
        SPA["Angular 22 SPA (Signals, Standalone Components, Lucide Icons)"]
        NGINX["Nginx Alpine (Reverse Proxy, Gzip, SPA Routing, Caching)"]
        SPA --> NGINX
    end

    subgraph ApiGateway ["API Gateway & Security Layer (Port 8080)"]
        AUTH_FILTER["JWT Authentication Filter (Stateless, Bearer Tokens)"]
        SEC_CTX["Spring Security 7 Context (Role-Based Access: CUSTOMER, SELLER, ADMIN)"]
        NGINX -->|"/api/*"| AUTH_FILTER
        AUTH_FILTER --> SEC_CTX
    end

    subgraph ServiceLayer ["Spring Boot 4 Backend Services"]
        AUTH_SVC["Auth Service (Rotation, BCrypt)"]
        CATALOG_SVC["Catalog Service (Search, Filter, Paging)"]
        CART_SVC["Cart & Wishlist Service"]
        COUPON_SVC["Coupon Engine (Caps, Min Orders, Expiries)"]
        CHECKOUT_SVC["Checkout Service (18% GST, Concurrency Locking)"]
        ORDER_SVC["Order & Fulfillment Service"]
        SELLER_SVC["Seller Inventory & Orders Service"]
        REVIEW_SVC["Review & Verified Purchase Service"]
        NOTIF_SVC["In-App Notification Dispatcher"]
        ANALYTICS_SVC["Executive BI Analytics Service"]

        SEC_CTX --> AUTH_SVC
        SEC_CTX --> CATALOG_SVC
        SEC_CTX --> CART_SVC
        SEC_CTX --> COUPON_SVC
        SEC_CTX --> CHECKOUT_SVC
        SEC_CTX --> ORDER_SVC
        SEC_CTX --> SELLER_SVC
        SEC_CTX --> REVIEW_SVC
        SEC_CTX --> NOTIF_SVC
        SEC_CTX --> ANALYTICS_SVC
    end

    subgraph DataLayer ["Data & Storage Layer (Port 3306)"]
        MYSQL[("MySQL 8.0 InnoDB Database (Pessimistic Locking, ACID Transactions)")]
        HIKARI["HikariCP Connection Pool (Max: 20, Idle: 5)"]
        CHECKOUT_SVC --> HIKARI
        ORDER_SVC --> HIKARI
        SELLER_SVC --> HIKARI
        CATALOG_SVC --> HIKARI
        HIKARI --> MYSQL
    end
```

---

## 🗄️ Database Entity-Relationship (ER) Schema

```mermaid
erDiagram
    USERS ||--o{ ADDRESSES : owns
    USERS ||--o{ REFRESH_TOKENS : holds
    USERS ||--o| CARTS : maintains
    USERS ||--o| WISHLISTS : maintains
    USERS ||--o{ ORDERS : places
    USERS ||--o{ REVIEWS : writes
    USERS ||--o{ NOTIFICATIONS : receives
    USERS ||--o{ COUPON_USAGES : redeems

    CATEGORIES ||--o{ PRODUCTS : categorizes
    BRANDS ||--o{ PRODUCTS : manufactures

    PRODUCTS ||--o{ PRODUCT_VARIANTS : contains
    PRODUCTS ||--o{ PRODUCT_IMAGES : exhibits
    PRODUCTS ||--o{ CART_ITEMS : includes
    PRODUCTS ||--o{ WISHLIST_ITEMS : saved_in
    PRODUCTS ||--o{ ORDER_ITEMS : ordered_as
    PRODUCTS ||--o{ REVIEWS : reviewed_by

    CARTS ||--o{ CART_ITEMS : contains
    WISHLISTS ||--o{ WISHLIST_ITEMS : contains

    ORDERS ||--o{ ORDER_ITEMS : encompasses
    ORDERS ||--o{ ORDER_STATUS_HISTORY : logs_transitions
    ORDERS ||--o{ COUPON_USAGES : records

    COUPONS ||--o{ COUPON_USAGES : tracks
```

---

## 🚀 Key Modules & Feature Highlights

### 1. Security & Identity Management (Week 1)
- **Stateless JWT Architecture:** Short-lived access tokens with automatic rotation of persistent refresh tokens.
- **Granular Role-Based Access Control (RBAC):** Dedicated permissions for `CUSTOMER`, `SELLER`, and `ADMIN`.
- **BCrypt Hashing:** Passwords hashed with salt factor 10. Self-registration as `ADMIN` blocked for protection.

### 2. Product Catalog & Taxonomy (Week 2)
- Multi-attribute filtering (category, price range, brand, sort by price/rating/newest).
- Debounced search query autocomplete with pagination support.
- Variant support (sizes, colors, custom SKUs) and gallery image carousels.

### 3. Shopping Cart & Wishlist (Week 3)
- Persistent server-side cart with automatic recalculation of subtotal and estimated taxes.
- Wishlist module with real-time toggle and one-click move-to-cart functionality.
- Real-time stock validation against inventory.

### 4. Promotion & Coupon Engine (Week 4)
- Fixed discount (`FLAT150`) and percentage discount (`FESTIVE20`) support.
- Configurable business rules: minimum cart spend, maximum discount caps, usage expiration dates, and per-user limits.
- Concurrency-safe atomic usage counters.

### 5. Checkout & India Localization (Week 5)
- Standardized to Indian Rupee (`₹ INR`) currency formatting throughout the platform.
- **Taxation:** Accurate 18% GST calculation on taxable order subtotals.
- **Shipping Tiers:** Free shipping for orders above ₹499; ₹99 flat rate below ₹499; ₹199 express expedited shipping.
- **Payment Methods:** Razorpay sandbox gateway, Credit/Debit cards, and Cash on Delivery (COD).
- **Address Book:** Multi-address management (`HOME`, `WORK`, `OTHER`) with inline selection.

### 6. Order Fulfillment & Lifecycle (Week 6)
- Finite-state order progression (`CONFIRMED` → `PROCESSING` → `SHIPPED` → `OUT_FOR_DELIVERY` → `DELIVERED` / `CANCELLED`).
- Audit logging: immutable `order_status_history` recording timestamps and tracking comments.
- Customer self-service order cancellation for pre-fulfillment states.

### 7. Merchant / Seller Portal (Week 7)
- Catalog CRUD: publish new merchandise, update pricing, upload images, manage variants.
- Real-time quick stock adjustment toolbar with low-stock warnings (`< 5` units).
- Order fulfillment console to advance order statuses with shipping carrier and tracking IDs.

### 8. Reviews, Analytics & In-App Notifications (Week 8)
- **Verified Purchase Reviews:** Automatic purchase verification badge; 1-to-5 star rating breakdown histogram; admin moderation workflow (`PENDING_MODERATION` → `APPROVED` / `REJECTED`).
- **In-App Notifications:** Real-time bell popover with unread badge counter, order status dispatch, and one-click read-all.
- **Admin BI Dashboard:** Executive KPI ribbon (GMV Revenue ₹, AOV ₹, Units Sold, Active Customers), 7-day revenue velocity bar chart, category market share meters, and bestsellers leaderboard.

### 9. Production Quality & DevOps (Week 9)
- **High-Concurrency Inventory Locking:** Pessimistic write locks (`@Lock(LockModeType.PESSIMISTIC_WRITE)`) preventing overselling and race conditions under simultaneous checkout bursts.
- **Test Automation:** Comprehensive JUnit 5, MockMvc, and Angular Jasmine/Vitest test suites.
- **Containerization:** Multi-stage Dockerfiles for backend (Eclipse Temurin 27) and frontend (Nginx Alpine) with automated health checks.
- **Docker Compose:** One-command orchestration of MySQL, Spring Boot, and Nginx.

---

## ⚡ Quickstart Guide

### Option A: 1-Command Docker Compose (Recommended)

Ensure Docker and Docker Compose are installed and running:

```bash
# Clone the repository
git clone https://github.com/your-username/shop-vibe.git
cd shop-vibe

# Build and start all services in the background
docker compose up --build -d

# Check running container health
docker compose ps
```

Once running:
- **Frontend Web UI:** `http://localhost` (or `http://localhost:4200`)
- **Backend API:** `http://localhost:8080/api`
- **Actuator Health:** `http://localhost:8080/actuator/health`

To stop:
```bash
docker compose down
```

---

### Option B: Local Bare-Metal Development

#### Prerequisites
- **Java:** JDK 27 installed (`java -version`)
- **Node.js:** v20+ or v22+ (`node -v`)
- **MySQL:** 8.0 running on `localhost:3306` with database `shopvibe_db` (user: `root`, password: `root`)

#### 1. Start the Backend (`shopvibe`)
```bash
cd shopvibe
./mvnw spring-boot:run
```
*The Spring Boot server will initialize and automatically execute data seeding for categories, products, test users, reviews, and coupons on `http://localhost:8080`.*

#### 2. Start the Frontend (`frontend`)
```bash
cd frontend
npm install
npm start
```
*Navigate to `http://localhost:4200` in your browser.*

---

## 🔑 Pre-Seeded Test Credentials

| Role | Email Address | Password | Permissions & Access |
|---|---|---|---|
| **Admin** | `admin@shopvibe.com` | `Admin@123` | Full access: Analytics dashboard, Review moderation, System management |
| **Seller** | `seller@shopvibe.com` | `Seller@123` | Merchant portal: Product management, Stock adjustments, Order fulfillment |
| **Customer** | `customer@shopvibe.com` | `Customer@123` | Shopping catalog, Cart, Wishlist, Checkout, Order tracking, Reviews |

---

## 📋 REST API Catalog

### Authentication (`/api/auth`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Register new customer account |
| `POST` | `/api/auth/login` | Public | Authenticate user & issue JWT pair |
| `GET` | `/api/auth/google/config` | Public | Fetch Google OAuth Client ID & availability status |
| `POST` | `/api/auth/google` | Public | Verify Google ID token for OAuth login/signup & issue JWT pair |
| `POST` | `/api/auth/forgot-password` | Public | Send 6-digit password reset OTP (5-min expiry) via email |
| `POST` | `/api/auth/resend-otp` | Public | Invalidate prior OTP and resend a fresh 6-digit OTP |
| `POST` | `/api/auth/verify-otp` | Public | Validate active 6-digit password reset OTP |
| `POST` | `/api/auth/reset-password` | Public | Reset password and immediately invalidate/consume used OTP |
| `POST` | `/api/auth/change-password` | Authenticated | Update password after verifying current password |
| `POST` | `/api/auth/refresh` | Public | Rotate refresh token & issue new access token |
| `POST` | `/api/auth/logout` | Authenticated | Revoke refresh token & invalidate session |
| `GET` | `/api/auth/me` | Authenticated | Get current authenticated user details |

### Catalog & Categories (`/api/products`, `/api/categories`, `/api/brands`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/products` | Public | Filtered & paginated product catalog |
| `GET` | `/api/products/{id}` | Public | Product details with variants & images |
| `GET` | `/api/products/slug/{slug}` | Public | Product details by slug |
| `GET` | `/api/categories` | Public | Category tree taxonomy |
| `GET` | `/api/brands` | Public | Active brands list |

### Cart & Wishlist (`/api/cart`, `/api/wishlist`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/cart` | Customer | Fetch current customer cart |
| `POST` | `/api/cart/items` | Customer | Add product/variant to cart |
| `PUT` | `/api/cart/items/{id}` | Customer | Update quantity in cart |
| `DELETE` | `/api/cart/items/{id}` | Customer | Remove line item from cart |
| `DELETE` | `/api/cart` | Customer | Clear cart contents |
| `GET` | `/api/wishlist` | Customer | Fetch customer wishlist |
| `POST` | `/api/wishlist/items` | Customer | Add product to wishlist |
| `DELETE` | `/api/wishlist/items/{productId}` | Customer | Remove product from wishlist |

### Coupons & Checkout (`/api/coupons`, `/api/checkout`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/coupons/validate` | Customer | Validate coupon code & calculate discount |
| `POST` | `/api/checkout/preview` | Customer | Live preview calculating 18% GST, shipping, discount |
| `POST` | `/api/checkout/place-order` | Customer | Concurrency-locked order placement & stock deduction |

### Orders & Tracking (`/api/orders`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/orders` | Customer | List customer order history |
| `GET` | `/api/orders/{id}` | Customer | Order details with tracking timeline |
| `POST` | `/api/orders/{id}/cancel` | Customer | Cancel unfulfilled order |

### Seller Portal (`/api/seller`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/seller/products` | Seller / Admin | List seller products with inventory metrics |
| `POST` | `/api/seller/products` | Seller / Admin | Create new catalog product |
| `PATCH` | `/api/seller/products/{id}/inventory` | Seller / Admin | Quick stock quantity adjustment |
| `GET` | `/api/seller/orders` | Seller / Admin | List orders requiring fulfillment |
| `PATCH` | `/api/seller/orders/{id}/status` | Seller / Admin | Advance order status with tracking details |

### Reviews & Moderation (`/api/products/{id}/reviews`, `/api/admin/reviews`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/products/{id}/reviews` | Public | Approved reviews & rating distribution histogram |
| `POST` | `/api/products/{id}/reviews` | Customer | Submit product review (auto-checks verified purchase) |
| `GET` | `/api/admin/reviews` | Admin | Filter reviews by status for moderation |
| `PATCH` | `/api/admin/reviews/{id}/status` | Admin | Approve or reject review |
| `DELETE` | `/api/admin/reviews/{id}` | Admin | Delete review |

### Notifications, Email & Analytics (`/api/notifications`, `/api/admin/mail`, `/api/admin/analytics`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/notifications` | Customer | Fetch in-app notifications |
| `PATCH` | `/api/notifications/{id}/read` | Customer | Mark single notification as read |
| `PATCH` | `/api/notifications/read-all` | Customer | Mark all notifications as read |
| `GET` | `/api/admin/mail/logs` | Admin | Fetch recent transactional email audit trail |
| `POST` | `/api/admin/mail/test` | Admin | Send and verify test transactional email |
| `GET` | `/api/admin/analytics/overview` | Admin | GMV revenue, 7-day velocity, category share, leaderboard |

---

## 🧪 Automated Testing Suite

### Running Backend Tests
Execute the comprehensive test suite verifying authentication security, coupon engine logic, 18% GST tax & shipping calculations, multi-threaded pessimistic inventory locking, and transactional email generation:

```bash
cd shopvibe
./mvnw test
```
*Current test results: **24 tests passed, 0 failures, 0 errors**.*

### Running Frontend Tests
Run the Angular reactive signals unit tests:

```bash
cd frontend
npx ng test --watch=false
```
*Current test results: **12 tests passed, 0 failures**.*

### Building Production Bundle
```bash
cd frontend
npm run build
```
*Generates optimized tree-shaken chunks in `frontend/dist/frontend/browser`.*

---

## 🛡️ Production Hardening & Best Practices

1. **Pessimistic Concurrency Control:** High-concurrency inventory deductions use `@Lock(LockModeType.PESSIMISTIC_WRITE)` to eliminate race conditions, double spending, and stock overselling during flash sales.
2. **Stateless Security:** Session fixation vulnerabilities are mitigated with stateless JWT Bearer authorization and token rotation.
3. **Database Integrity:** Foreign key constraints, atomic transactions (`@Transactional`), and optimistic/pessimistic locking ensure zero data corruption.
4. **Resilient Containerization:** Docker multi-stage builds isolate build tooling from production runtimes, keeping images minimal and secure with non-root runtime users.
5. **Observability:** Spring Boot Actuator health and metrics probes (`/actuator/health`) are pre-configured for Kubernetes or Docker Compose health monitoring.

---

## 📄 License
This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.
