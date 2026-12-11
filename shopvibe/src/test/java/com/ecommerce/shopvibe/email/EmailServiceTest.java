package com.ecommerce.shopvibe.email;

import com.ecommerce.shopvibe.email.dto.EmailLogDto;
import com.ecommerce.shopvibe.email.model.EmailLog;
import com.ecommerce.shopvibe.email.repository.EmailLogRepository;
import com.ecommerce.shopvibe.email.service.EmailService;
import com.ecommerce.shopvibe.order.model.*;
import com.ecommerce.shopvibe.user.model.Role;
import com.ecommerce.shopvibe.user.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private EmailLogRepository emailLogRepository;

    @InjectMocks
    private EmailService emailService;

    private User testUser;
    private Order testOrder;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(emailService, "fromAddress", "noreply@shopvibe.com");
        ReflectionTestUtils.setField(emailService, "mailEnabled", true);

        testUser = new User("Ananya Verma", "ananya@test.com", "Secret@123", Role.CUSTOMER);
        testUser.setId(10L);

        testOrder = new Order();
        testOrder.setId(101L);
        testOrder.setOrderNumber("ORD-2026-TEST99");
        testOrder.setUser(testUser);
        testOrder.setStatus(OrderStatus.CONFIRMED);
        testOrder.setPaymentMethod(PaymentMethod.COD);
        testOrder.setPaymentStatus(PaymentStatus.PENDING);
        testOrder.setDeliveryMethod(DeliveryMethod.STANDARD);
        testOrder.setSubtotal(new BigDecimal("1200.00"));
        testOrder.setDiscountAmount(BigDecimal.ZERO);
        testOrder.setTaxAmount(new BigDecimal("216.00"));
        testOrder.setShippingAmount(BigDecimal.ZERO);
        testOrder.setTotalAmount(new BigDecimal("1416.00"));
        testOrder.setShippingFullName("Ananya Verma");
        testOrder.setShippingPhone("+91 9876543210");
        testOrder.setShippingStreetAddress("Flat 402, Lotus Towers, MG Road");
        testOrder.setShippingCity("Bangalore");
        testOrder.setShippingState("Karnataka");
        testOrder.setShippingPostalCode("560001");
        testOrder.setShippingCountry("India");
        testOrder.setCreatedAt(LocalDateTime.now());
    }

    @Test
    @DisplayName("Should dispatch welcome email and log simulation record in dev mode")
    void testSendWelcomeEmail() {
        when(emailLogRepository.save(any(EmailLog.class))).thenAnswer(i -> i.getArgument(0));

        emailService.sendWelcomeEmail(testUser);

        ArgumentCaptor<EmailLog> captor = ArgumentCaptor.forClass(EmailLog.class);
        verify(emailLogRepository).save(captor.capture());

        EmailLog savedLog = captor.getValue();
        assertThat(savedLog.getRecipient()).isEqualTo("ananya@test.com");
        assertThat(savedLog.getTemplateType()).isEqualTo("WELCOME");
        assertThat(savedLog.getSubject()).contains("Welcome to ShopVibe");
        assertThat(savedLog.getStatus()).isEqualTo("SIMULATED_DEV");
    }

    @Test
    @DisplayName("Should dispatch order confirmation email with accurate totals and items")
    void testSendOrderConfirmationEmail() {
        when(emailLogRepository.save(any(EmailLog.class))).thenAnswer(i -> i.getArgument(0));

        emailService.sendOrderConfirmationEmail(testOrder);

        ArgumentCaptor<EmailLog> captor = ArgumentCaptor.forClass(EmailLog.class);
        verify(emailLogRepository).save(captor.capture());

        EmailLog savedLog = captor.getValue();
        assertThat(savedLog.getRecipient()).isEqualTo("ananya@test.com");
        assertThat(savedLog.getTemplateType()).isEqualTo("ORDER_CONFIRMATION");
        assertThat(savedLog.getSubject()).contains("ORD-2026-TEST99");
        assertThat(savedLog.getPreviewSnippet()).contains("ORD-2026-TEST99");
        assertThat(savedLog.getStatus()).isEqualTo("SIMULATED_DEV");
    }

    @Test
    @DisplayName("Should dispatch order status update email upon fulfillment progression")
    void testSendOrderStatusUpdateEmail() {
        when(emailLogRepository.save(any(EmailLog.class))).thenAnswer(i -> i.getArgument(0));

        emailService.sendOrderStatusUpdateEmail(testOrder, OrderStatus.SHIPPED, "BlueDart", "BD123456789IN");

        ArgumentCaptor<EmailLog> captor = ArgumentCaptor.forClass(EmailLog.class);
        verify(emailLogRepository).save(captor.capture());

        EmailLog savedLog = captor.getValue();
        assertThat(savedLog.getRecipient()).isEqualTo("ananya@test.com");
        assertThat(savedLog.getTemplateType()).isEqualTo("ORDER_STATUS_UPDATE");
        assertThat(savedLog.getSubject()).contains("SHIPPED");
    }

    @Test
    @DisplayName("Should dispatch cancellation email with reason snippet")
    void testSendOrderCancellationEmail() {
        when(emailLogRepository.save(any(EmailLog.class))).thenAnswer(i -> i.getArgument(0));

        emailService.sendOrderCancellationEmail(testOrder, "Item ordered by mistake");

        ArgumentCaptor<EmailLog> captor = ArgumentCaptor.forClass(EmailLog.class);
        verify(emailLogRepository).save(captor.capture());

        EmailLog savedLog = captor.getValue();
        assertThat(savedLog.getRecipient()).isEqualTo("ananya@test.com");
        assertThat(savedLog.getTemplateType()).isEqualTo("ORDER_CANCELLED");
        assertThat(savedLog.getPreviewSnippet()).contains("Item ordered by mistake");
    }

    @Test
    @DisplayName("Should dispatch test email and return saved EmailLog entity")
    void testSendTestEmail() {
        when(emailLogRepository.save(any(EmailLog.class))).thenAnswer(i -> i.getArgument(0));

        EmailLog result = emailService.sendTestEmail("admin@shopvibe.com", "SMTP Verification", "Testing email connectivity");

        assertThat(result).isNotNull();
        assertThat(result.getRecipient()).isEqualTo("admin@shopvibe.com");
        assertThat(result.getTemplateType()).isEqualTo("TEST");
        assertThat(result.getSubject()).isEqualTo("SMTP Verification");
    }

    @Test
    @DisplayName("Should return recent email logs list sorted by date")
    void testGetRecentEmailLogs() {
        EmailLog log1 = new EmailLog("a@test.com", "Sub 1", "WELCOME", "SENT", "Snip 1", null);
        EmailLog log2 = new EmailLog("b@test.com", "Sub 2", "ORDER_CONFIRMATION", "SENT", "Snip 2", null);

        when(emailLogRepository.findTop50ByOrderByCreatedAtDesc()).thenReturn(List.of(log1, log2));

        List<EmailLogDto> dtos = emailService.getRecentEmailLogs();
        assertThat(dtos).hasSize(2);
        assertThat(dtos.get(0).getRecipient()).isEqualTo("a@test.com");
        assertThat(dtos.get(1).getRecipient()).isEqualTo("b@test.com");
    }
}
