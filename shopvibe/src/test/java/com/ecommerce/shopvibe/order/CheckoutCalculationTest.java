package com.ecommerce.shopvibe.order;

import com.ecommerce.shopvibe.address.repository.AddressRepository;
import com.ecommerce.shopvibe.cart.model.Cart;
import com.ecommerce.shopvibe.cart.model.CartItem;
import com.ecommerce.shopvibe.cart.repository.CartItemRepository;
import com.ecommerce.shopvibe.cart.repository.CartRepository;
import com.ecommerce.shopvibe.catalog.model.Product;
import com.ecommerce.shopvibe.catalog.repository.ProductRepository;
import com.ecommerce.shopvibe.catalog.repository.ProductVariantRepository;
import com.ecommerce.shopvibe.coupon.dto.CouponValidationResponse;
import com.ecommerce.shopvibe.coupon.model.DiscountType;
import com.ecommerce.shopvibe.coupon.repository.CouponRepository;
import com.ecommerce.shopvibe.coupon.service.CouponService;
import com.ecommerce.shopvibe.notification.service.NotificationService;
import com.ecommerce.shopvibe.order.dto.CheckoutPreviewRequest;
import com.ecommerce.shopvibe.order.dto.CheckoutPreviewResponse;
import com.ecommerce.shopvibe.order.model.DeliveryMethod;
import com.ecommerce.shopvibe.order.repository.OrderRepository;
import com.ecommerce.shopvibe.order.service.CheckoutService;
import com.ecommerce.shopvibe.user.model.Role;
import com.ecommerce.shopvibe.user.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CheckoutCalculationTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private AddressRepository addressRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductVariantRepository productVariantRepository;

    @Mock
    private CouponRepository couponRepository;

    @Mock
    private CouponService couponService;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private NotificationService notificationService;

    @Mock
    private com.ecommerce.shopvibe.email.service.EmailService emailService;

    @InjectMocks
    private CheckoutService checkoutService;

    private User testUser;
    private Cart mockCart;
    private CartItem mockItem;

    @BeforeEach
    void setUp() {
        testUser = new User("Priya Patel", "priya@test.com", "pass", Role.CUSTOMER);
        mockCart = new Cart(testUser);

        Product product = new Product();
        product.setName("Artisan Cotton Kurta");
        product.setBasePrice(new BigDecimal("600.00"));

        mockItem = new CartItem(mockCart, product, null, 1);
        mockCart.getItems().add(mockItem);
    }

    @Test
    @DisplayName("Should grant free shipping when subtotal >= ₹499 (Standard Delivery)")
    void testFreeShippingThresholdMet() {
        when(cartRepository.findWithItemsByUser(testUser)).thenReturn(Optional.of(mockCart));

        CheckoutPreviewRequest request = new CheckoutPreviewRequest();
        request.setDeliveryMethod(DeliveryMethod.STANDARD);

        CheckoutPreviewResponse preview = checkoutService.previewCheckout(testUser, request);

        // Subtotal = 600.00 >= 499 => shipping = 0.00
        assertThat(preview.getShippingCost()).isEqualByComparingTo(BigDecimal.ZERO);
        // Tax = 18% of 600.00 = 108.00
        assertThat(preview.getTaxAmount()).isEqualByComparingTo(new BigDecimal("108.00"));
        // Total = 600.00 + 0 + 108.00 = 708.00
        assertThat(preview.getTotal()).isEqualByComparingTo(new BigDecimal("708.00"));
    }

    @Test
    @DisplayName("Should charge ₹99 standard shipping when subtotal < ₹499")
    void testStandardShippingWhenBelowThreshold() {
        mockCart.getItems().clear();
        Product cheapProduct = new Product();
        cheapProduct.setName("Handmade Bookmark");
        cheapProduct.setBasePrice(new BigDecimal("350.00"));
        CartItem cheapItem = new CartItem(mockCart, cheapProduct, null, 1);
        mockCart.getItems().add(cheapItem);

        when(cartRepository.findWithItemsByUser(testUser)).thenReturn(Optional.of(mockCart));

        CheckoutPreviewRequest request = new CheckoutPreviewRequest();
        request.setDeliveryMethod(DeliveryMethod.STANDARD);

        CheckoutPreviewResponse preview = checkoutService.previewCheckout(testUser, request);

        // Subtotal = 350.00 < 499 => shipping = 99.00
        assertThat(preview.getShippingCost()).isEqualByComparingTo(new BigDecimal("99.00"));
        // Tax = 18% of 350.00 = 63.00
        assertThat(preview.getTaxAmount()).isEqualByComparingTo(new BigDecimal("63.00"));
        // Total = 350.00 + 99.00 + 63.00 = 512.00
        assertThat(preview.getTotal()).isEqualByComparingTo(new BigDecimal("512.00"));
    }

    @Test
    @DisplayName("Should charge ₹199 for Express delivery regardless of subtotal")
    void testExpressDeliveryRate() {
        when(cartRepository.findWithItemsByUser(testUser)).thenReturn(Optional.of(mockCart));

        CheckoutPreviewRequest request = new CheckoutPreviewRequest();
        request.setDeliveryMethod(DeliveryMethod.EXPRESS);

        CheckoutPreviewResponse preview = checkoutService.previewCheckout(testUser, request);

        assertThat(preview.getShippingCost()).isEqualByComparingTo(new BigDecimal("199.00"));
        assertThat(preview.getTaxAmount()).isEqualByComparingTo(new BigDecimal("108.00"));
        // Total = 600 + 199 + 108 = 907.00
        assertThat(preview.getTotal()).isEqualByComparingTo(new BigDecimal("907.00"));
    }

    @Test
    @DisplayName("Should apply coupon discount before 18% GST calculation")
    void testCouponDiscountAppliedBeforeTax() {
        when(cartRepository.findWithItemsByUser(testUser)).thenReturn(Optional.of(mockCart));

        CouponValidationResponse couponRes = CouponValidationResponse.valid(
                "SAVE100",
                DiscountType.FIXED_AMOUNT,
                new BigDecimal("100.00"),
                new BigDecimal("100.00"),
                new BigDecimal("500.00"),
                "Applied successfully"
        );
        when(couponService.validateCoupon(eq(testUser), eq("SAVE100"), any(BigDecimal.class)))
                .thenReturn(couponRes);

        CheckoutPreviewRequest request = new CheckoutPreviewRequest();
        request.setDeliveryMethod(DeliveryMethod.STANDARD);
        request.setCouponCode("SAVE100");

        CheckoutPreviewResponse preview = checkoutService.previewCheckout(testUser, request);

        assertThat(preview.isCouponApplied()).isTrue();
        assertThat(preview.getDiscountAmount()).isEqualByComparingTo(new BigDecimal("100.00"));
        // Taxable amount = 600 - 100 = 500. Tax = 18% of 500 = 90.00
        assertThat(preview.getTaxAmount()).isEqualByComparingTo(new BigDecimal("90.00"));
        // Shipping is free (subtotal was 600 >= 499)
        assertThat(preview.getShippingCost()).isEqualByComparingTo(BigDecimal.ZERO);
        // Total = (600 - 100) + 0 + 90 = 590.00
        assertThat(preview.getTotal()).isEqualByComparingTo(new BigDecimal("590.00"));
    }
}
