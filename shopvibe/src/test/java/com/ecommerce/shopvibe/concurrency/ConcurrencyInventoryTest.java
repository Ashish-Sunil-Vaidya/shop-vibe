package com.ecommerce.shopvibe.concurrency;

import com.ecommerce.shopvibe.catalog.model.Product;
import com.ecommerce.shopvibe.catalog.model.ProductStatus;
import com.ecommerce.shopvibe.catalog.model.ProductVariant;
import com.ecommerce.shopvibe.catalog.repository.ProductRepository;
import com.ecommerce.shopvibe.catalog.repository.ProductVariantRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(ConcurrencyInventoryTest.ConcurrencyConfig.class)
class ConcurrencyInventoryTest {

    @TestConfiguration
    static class ConcurrencyConfig {
        @Bean
        public InventoryDeductor inventoryDeductor(ProductVariantRepository repository) {
            return new InventoryDeductor(repository);
        }
    }

    public static class InventoryDeductor {
        private final ProductVariantRepository repository;

        public InventoryDeductor(ProductVariantRepository repository) {
            this.repository = repository;
        }

        @Transactional
        public boolean deductStock(Long variantId, int qty) {
            ProductVariant variant = repository.findByIdWithPessimisticLock(variantId)
                    .orElseThrow(() -> new IllegalStateException("Variant not found: " + variantId));

            if (variant.getStockQuantity() >= qty) {
                variant.setStockQuantity(variant.getStockQuantity() - qty);
                repository.save(variant);
                return true;
            }
            return false;
        }
    }

    @Autowired
    private InventoryDeductor inventoryDeductor;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductVariantRepository productVariantRepository;

    @Test
    @DisplayName("Pessimistic write locking should prevent overselling under concurrent purchase requests")
    void testConcurrentInventoryDeductionPreventsOverselling() throws InterruptedException {
        // Setup a product with a single variant having exactly 5 items in stock
        String uniqueSuffix = UUID.randomUUID().toString().substring(0, 8);
        Product product = new Product();
        product.setName("Limited Silk Saree " + uniqueSuffix);
        product.setSlug("limited-silk-saree-" + uniqueSuffix);
        product.setDescription("Exquisite limited edition silk saree");
        product.setBasePrice(new BigDecimal("1999.00"));
        product.setStatus(ProductStatus.PUBLISHED);
        Product savedProduct = productRepository.save(product);

        ProductVariant variant = new ProductVariant("SKU-CONCUR-" + uniqueSuffix, "Standard", new BigDecimal("1999.00"), 5);
        variant.setProduct(savedProduct);
        ProductVariant savedVariant = productVariantRepository.save(variant);
        Long variantId = savedVariant.getId();

        // 10 concurrent customer threads competing for 5 available stock items
        int threadCount = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch readyLatch = new CountDownLatch(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threadCount);

        AtomicInteger successfulPurchases = new AtomicInteger(0);
        AtomicInteger failedPurchases = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                readyLatch.countDown();
                try {
                    startLatch.await(); // Synchronize thread fire
                    boolean acquired = inventoryDeductor.deductStock(variantId, 1);
                    if (acquired) {
                        successfulPurchases.incrementAndGet();
                    } else {
                        failedPurchases.incrementAndGet();
                    }
                } catch (Exception e) {
                    failedPurchases.incrementAndGet();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        // Wait until all threads are queued, then release all threads simultaneously
        readyLatch.await(5, TimeUnit.SECONDS);
        startLatch.countDown();

        boolean finished = doneLatch.await(15, TimeUnit.SECONDS);
        executor.shutdown();

        assertThat(finished).isTrue();
        assertThat(successfulPurchases.get()).isEqualTo(5);
        assertThat(failedPurchases.get()).isEqualTo(5);

        // Verify remaining stock in database is exactly 0
        ProductVariant finalVariant = productVariantRepository.findById(variantId).orElseThrow();
        assertThat(finalVariant.getStockQuantity()).isEqualTo(0);
    }
}
