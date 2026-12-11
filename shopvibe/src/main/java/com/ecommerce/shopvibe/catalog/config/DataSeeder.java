package com.ecommerce.shopvibe.catalog.config;

import com.ecommerce.shopvibe.catalog.model.*;
import com.ecommerce.shopvibe.catalog.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final ProductRepository productRepository;
    private final com.ecommerce.shopvibe.coupon.repository.CouponRepository couponRepository;
    private final com.ecommerce.shopvibe.user.repository.UserRepository userRepository;
    private final org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;
    private final com.ecommerce.shopvibe.review.repository.ReviewRepository reviewRepository;
    private final com.ecommerce.shopvibe.notification.repository.NotificationRepository notificationRepository;
    private final com.ecommerce.shopvibe.email.repository.EmailLogRepository emailLogRepository;

    public DataSeeder(
            CategoryRepository categoryRepository,
            BrandRepository brandRepository,
            ProductRepository productRepository,
            com.ecommerce.shopvibe.coupon.repository.CouponRepository couponRepository,
            com.ecommerce.shopvibe.user.repository.UserRepository userRepository,
            org.springframework.security.crypto.password.PasswordEncoder passwordEncoder,
            com.ecommerce.shopvibe.review.repository.ReviewRepository reviewRepository,
            com.ecommerce.shopvibe.notification.repository.NotificationRepository notificationRepository,
            com.ecommerce.shopvibe.email.repository.EmailLogRepository emailLogRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.brandRepository = brandRepository;
        this.productRepository = productRepository;
        this.couponRepository = couponRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.reviewRepository = reviewRepository;
        this.notificationRepository = notificationRepository;
        this.emailLogRepository = emailLogRepository;
    }

    @Override
    public void run(String... args) {
        seedUsers();
        seedCoupons();

        if (categoryRepository.count() == 0 || productRepository.count() == 0) {
            seedCatalog();
        }

        seedReviews();
        seedNotifications();
        seedEmailLogs();
    }

    private void seedCatalog() {
        // 1. Seed Categories
        Category electronics = categoryRepository.save(new Category(
                "Electronics", "electronics", "Gadgets, smartphones, audio & smart devices",
                "https://images.unsplash.com/photo-1498049794561-7780e7231661?w=500&auto=format&fit=crop&q=60"
        ));
        Category fashion = categoryRepository.save(new Category(
                "Fashion", "fashion", "Apparel, footwear and accessories",
                "https://images.unsplash.com/photo-1445205170230-053b83016050?w=500&auto=format&fit=crop&q=60"
        ));
        Category home = categoryRepository.save(new Category(
                "Home & Living", "home-living", "Modern furniture, decor and appliances",
                "https://images.unsplash.com/photo-1513694203232-719a280e022f?w=500&auto=format&fit=crop&q=60"
        ));
        Category sports = categoryRepository.save(new Category(
                "Sports & Fitness", "sports-fitness", "Gym equipment, athletic wear and accessories",
                "https://images.unsplash.com/photo-1517838277536-f5f99be501cd?w=500&auto=format&fit=crop&q=60"
        ));

        // 2. Seed Brands
        Brand apple = brandRepository.save(new Brand("Apple", "apple", "https://logo.clearbit.com/apple.com"));
        Brand sony = brandRepository.save(new Brand("Sony", "sony", "https://logo.clearbit.com/sony.com"));
        Brand nike = brandRepository.save(new Brand("Nike", "nike", "https://logo.clearbit.com/nike.com"));
        Brand adidas = brandRepository.save(new Brand("Adidas", "adidas", "https://logo.clearbit.com/adidas.com"));
        Brand logitech = brandRepository.save(new Brand("Logitech", "logitech", "https://logo.clearbit.com/logitech.com"));

        // 3. Seed Products
        // Product 1: Sony WH-1000XM5
        Product p1 = new Product(
                "Sony WH-1000XM5 Wireless Noise-Cancelling Headphones",
                "sony-wh-1000xm5-wireless-noise-cancelling-headphones",
                "Industry-leading noise cancellation with two processors and 8 microphones. Exceptional sound quality engineered to perfection with High-Resolution Audio.",
                new BigDecimal("29990.00"),
                15.0,
                electronics,
                sony
        );
        p1.addImage(new ProductImage("https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=800&auto=format&fit=crop&q=80", true, 0));
        p1.addImage(new ProductImage("https://images.unsplash.com/photo-1484704849700-f032a568e944?w=800&auto=format&fit=crop&q=80", false, 1));
        p1.addVariant(new ProductVariant("SONY-WH-BLK", "Black", new BigDecimal("29990.00"), 45));
        p1.addVariant(new ProductVariant("SONY-WH-SLV", "Silver", new BigDecimal("29990.00"), 20));
        productRepository.save(p1);

        // Product 2: Apple Watch Ultra 2
        Product p2 = new Product(
                "Apple Watch Ultra 2 Titanium Case",
                "apple-watch-ultra-2-titanium-case",
                "The most rugged and capable Apple Watch. Designed for outdoor adventure and endurance sports with a 49mm titanium case, precision dual-frequency GPS, and up to 36 hours of battery life.",
                new BigDecimal("89900.00"),
                5.0,
                electronics,
                apple
        );
        p2.addImage(new ProductImage("https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=800&auto=format&fit=crop&q=80", true, 0));
        p2.addImage(new ProductImage("https://images.unsplash.com/photo-1546868871-7041f2a55e12?w=800&auto=format&fit=crop&q=80", false, 1));
        p2.addVariant(new ProductVariant("AW-ULTRA-ORANGE", "Orange Ocean Band", new BigDecimal("89900.00"), 30));
        p2.addVariant(new ProductVariant("AW-ULTRA-BLUE", "Blue Trail Loop", new BigDecimal("89900.00"), 15));
        productRepository.save(p2);

        // Product 3: Nike Air Zoom Pegasus
        Product p3 = new Product(
                "Nike Air Zoom Pegasus Road Running Shoes",
                "nike-air-zoom-pegasus-road-running-shoes",
                "A springy ride for any run, the Pegasus familiar, just-for-you feel returns to help you accomplish your goals. This milestone version has the same responsiveness you love, but improved comfort in sensitive areas of your foot.",
                new BigDecimal("10495.00"),
                20.0,
                sports,
                nike
        );
        p3.addImage(new ProductImage("https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=800&auto=format&fit=crop&q=80", true, 0));
        p3.addImage(new ProductImage("https://images.unsplash.com/photo-1608231387042-66d1773070a5?w=800&auto=format&fit=crop&q=80", false, 1));
        p3.addVariant(new ProductVariant("NIKE-PEG-US9", "Size UK/India 8 - Crimson Red", new BigDecimal("10495.00"), 60));
        p3.addVariant(new ProductVariant("NIKE-PEG-US10", "Size UK/India 9 - Crimson Red", new BigDecimal("10495.00"), 40));
        p3.addVariant(new ProductVariant("NIKE-PEG-US11", "Size UK/India 10 - Crimson Red", new BigDecimal("10495.00"), 25));
        productRepository.save(p3);

        // Product 4: Logitech MX Master 3S
        Product p4 = new Product(
                "Logitech MX Master 3S Performance Wireless Mouse",
                "logitech-mx-master-3s-performance-wireless-mouse",
                "An icon remastered. Feel every moment of your workflow with even more precision, tactility, and performance, thanks to Quiet Clicks and an 8,000 DPI track-on-glass sensor.",
                new BigDecimal("8995.00"),
                10.0,
                electronics,
                logitech
        );
        p4.addImage(new ProductImage("https://images.unsplash.com/photo-1615663245857-ac93bb7c39e7?w=800&auto=format&fit=crop&q=80", true, 0));
        p4.addVariant(new ProductVariant("LOGI-MX3S-GRAPHITE", "Graphite", new BigDecimal("8995.00"), 50));
        p4.addVariant(new ProductVariant("LOGI-MX3S-GRAY", "Pale Gray", new BigDecimal("8995.00"), 35));
        productRepository.save(p4);

        // Product 5: Adidas Originals Trefoil Hoodie
        Product p5 = new Product(
                "Adidas Originals Trefoil Heavyweight Hoodie",
                "adidas-originals-trefoil-heavyweight-hoodie",
                "Made from soft French terry cotton, this everyday pullover brings iconic heritage sport style with relaxed modern comfort.",
                new BigDecimal("4999.00"),
                0.0,
                fashion,
                adidas
        );
        p5.addImage(new ProductImage("https://images.unsplash.com/photo-1556905055-8f358a7a47b2?w=800&auto=format&fit=crop&q=80", true, 0));
        p5.addVariant(new ProductVariant("ADI-HD-M", "Medium - Black", new BigDecimal("4999.00"), 40));
        p5.addVariant(new ProductVariant("ADI-HD-L", "Large - Black", new BigDecimal("4999.00"), 25));
        p5.addVariant(new ProductVariant("ADI-HD-XL", "Extra Large - Black", new BigDecimal("4999.00"), 10));
        productRepository.save(p5);

        // Product 6: Minimalist Ceramic Coffee Mug Set
        Product p6 = new Product(
                "Minimalist Nordic Ceramic Mug Set (4-Pack)",
                "minimalist-nordic-ceramic-mug-set-4-pack",
                "Handcrafted stoneware ceramic mugs with a matte glaze finish. Dishwasher and microwave safe, designed for tea and artisan espresso brewing.",
                new BigDecimal("1299.00"),
                25.0,
                home,
                null
        );
        p6.addImage(new ProductImage("https://images.unsplash.com/photo-1514432324607-a09d9b4aefdd?w=800&auto=format&fit=crop&q=80", true, 0));
        p6.addVariant(new ProductVariant("MUG-SET-MATTE", "Matte Sand & Charcoal", new BigDecimal("1299.00"), 80));
        productRepository.save(p6);
    }

    private void seedCoupons() {
        if (couponRepository.count() > 0) {
            return;
        }

        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        java.time.LocalDateTime oneYearLater = now.plusYears(1);

        // Coupon 1: WELCOME10 - 10% off, min order ₹499, max discount ₹500
        couponRepository.save(new com.ecommerce.shopvibe.coupon.model.Coupon(
                "WELCOME10",
                com.ecommerce.shopvibe.coupon.model.DiscountType.PERCENTAGE,
                new BigDecimal("10.00"),
                new BigDecimal("499.00"),
                new BigDecimal("500.00"),
                now.minusDays(1),
                oneYearLater,
                500,
                2
        ));

        // Coupon 2: FLAT200 - ₹200 off, min order ₹999
        couponRepository.save(new com.ecommerce.shopvibe.coupon.model.Coupon(
                "FLAT200",
                com.ecommerce.shopvibe.coupon.model.DiscountType.FIXED_AMOUNT,
                new BigDecimal("200.00"),
                new BigDecimal("999.00"),
                new BigDecimal("200.00"),
                now.minusDays(1),
                oneYearLater,
                200,
                1
        ));

        // Coupon 3: SUPER500 - 50% flash discount, min order ₹999, max discount ₹1000
        couponRepository.save(new com.ecommerce.shopvibe.coupon.model.Coupon(
                "SUPER500",
                com.ecommerce.shopvibe.coupon.model.DiscountType.PERCENTAGE,
                new BigDecimal("50.00"),
                new BigDecimal("999.00"),
                new BigDecimal("1000.00"),
                now.minusDays(1),
                oneYearLater,
                50,
                1
        ));
    }

    private void seedUsers() {
        if (!userRepository.existsByEmail("admin@shopvibe.com")) {
            userRepository.save(new com.ecommerce.shopvibe.user.model.User(
                    "ShopVibe Admin",
                    "admin@shopvibe.com",
                    passwordEncoder.encode("Admin@123"),
                    com.ecommerce.shopvibe.user.model.Role.ADMIN
            ));
        }

        if (!userRepository.existsByEmail("seller@shopvibe.com")) {
            userRepository.save(new com.ecommerce.shopvibe.user.model.User(
                    "ShopVibe Verified Seller",
                    "seller@shopvibe.com",
                    passwordEncoder.encode("Seller@123"),
                    com.ecommerce.shopvibe.user.model.Role.SELLER
            ));
        }
    }

    private void seedReviews() {
        if (reviewRepository.count() > 0) {
            return;
        }

        List<Product> products = productRepository.findAll();
        if (products.isEmpty()) {
            return;
        }

        userRepository.findByEmail("admin@shopvibe.com").ifPresent(adminUser -> {
            Product p1 = products.get(0);
            reviewRepository.save(new com.ecommerce.shopvibe.review.model.Review(
                    p1,
                    adminUser,
                    5,
                    "Absolutely phenomenal soundstage & ANC!",
                    "The active noise cancellation is unmatched. Seamless Bluetooth multipoint connection between my MacBook and phone. Highs and bass are crystal clear.",
                    true
            ));

            if (products.size() > 1) {
                Product p2 = products.get(1);
                reviewRepository.save(new com.ecommerce.shopvibe.review.model.Review(
                        p2,
                        adminUser,
                        5,
                        "Fastest performance and stunning titanium build",
                        "Upgraded from an older device and the battery efficiency is extraordinary. The camera system captures stunning 4K ProRES footage.",
                        true
                ));
            }

            if (products.size() > 2) {
                Product p3 = products.get(2);
                reviewRepository.save(new com.ecommerce.shopvibe.review.model.Review(
                        p3,
                        adminUser,
                        4,
                        "Incredible cushioning for everyday road runs",
                        "Very breathable mesh upper. Runs true to size with superior energy return on hard pavement.",
                        true
                ));
            }
        });
    }

    private void seedNotifications() {
        if (notificationRepository.count() > 0) {
            return;
        }

        userRepository.findByEmail("admin@shopvibe.com").ifPresent(adminUser -> {
            notificationRepository.save(new com.ecommerce.shopvibe.notification.model.Notification(
                    adminUser,
                    "Welcome to ShopVibe Command Center",
                    "Your administrative dashboard is configured with real-time sales telemetry, RBAC moderation, and catalog analytics.",
                    com.ecommerce.shopvibe.notification.model.NotificationType.SYSTEM,
                    "SYS-INIT"
            ));

            notificationRepository.save(new com.ecommerce.shopvibe.notification.model.Notification(
                    adminUser,
                    "Festival Sale Telemetry Activated",
                    "Platform promotional campaigns are live. Check the Analytics tab for real-time conversion rates.",
                    com.ecommerce.shopvibe.notification.model.NotificationType.PROMOTION,
                    "PROMO-2026"
            ));
        });

        userRepository.findByEmail("seller@shopvibe.com").ifPresent(sellerUser -> {
            notificationRepository.save(new com.ecommerce.shopvibe.notification.model.Notification(
                    sellerUser,
                    "Seller Hub Activated",
                    "Your seller catalog is ready. Monitor your incoming fulfillment queue and update inventory levels seamlessly.",
                    com.ecommerce.shopvibe.notification.model.NotificationType.SYSTEM,
                    "SELLER-INIT"
            ));
        });
    }

    private void seedEmailLogs() {
        if (emailLogRepository.count() > 0) {
            return;
        }

        emailLogRepository.save(new com.ecommerce.shopvibe.email.model.EmailLog(
                "customer@shopvibe.com",
                "Welcome to ShopVibe — Celebrate India's Finest Crafts!",
                "WELCOME",
                "SIMULATED_DEV",
                "Welcome customer@shopvibe.com to ShopVibe India. Your journey into authentic craftsmanship begins.",
                null
        ));

        emailLogRepository.save(new com.ecommerce.shopvibe.email.model.EmailLog(
                "customer@shopvibe.com",
                "Order Confirmed: #ORD-2026-1001 — ShopVibe",
                "ORDER_CONFIRMATION",
                "SIMULATED_DEV",
                "Order #ORD-2026-1001 confirmed for ₹2,478.00 with 2 item(s). Delivering to Bangalore, Karnataka.",
                null
        ));

        emailLogRepository.save(new com.ecommerce.shopvibe.email.model.EmailLog(
                "customer@shopvibe.com",
                "Order #ORD-2026-1001 Status: SHIPPED",
                "ORDER_STATUS_UPDATE",
                "SIMULATED_DEV",
                "Order #ORD-2026-1001 is now SHIPPED via BlueDart Express (Tracking: BD994827102IN).",
                null
        ));
    }
}
