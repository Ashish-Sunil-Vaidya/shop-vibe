package com.ecommerce.shopvibe.email.service;

import com.ecommerce.shopvibe.common.exception.BadRequestException;
import com.ecommerce.shopvibe.email.dto.EmailLogDto;
import com.ecommerce.shopvibe.email.model.EmailLog;
import com.ecommerce.shopvibe.email.repository.EmailLogRepository;
import com.ecommerce.shopvibe.order.model.Order;
import com.ecommerce.shopvibe.order.model.OrderItem;
import com.ecommerce.shopvibe.order.model.OrderStatus;
import com.ecommerce.shopvibe.user.model.User;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    @Autowired(required = false)
    private JavaMailSender mailSender;

    private final EmailLogRepository emailLogRepository;

    @Value("${app.mail.from:noreply@shopvibe.com}")
    private String fromAddress;

    @Value("${app.mail.enabled:true}")
    private boolean mailEnabled;

    public EmailService(EmailLogRepository emailLogRepository) {
        this.emailLogRepository = emailLogRepository;
    }

    @Transactional(readOnly = true)
    public List<EmailLogDto> getRecentEmailLogs() {
        return emailLogRepository.findTop50ByOrderByCreatedAtDesc()
                .stream()
                .map(EmailLogDto::fromEntity)
                .collect(Collectors.toList());
    }

    @Async
    public void sendWelcomeEmail(User user) {
        if (user == null || user.getEmail() == null) return;

        String subject = "Welcome to ShopVibe — Celebrate India's Finest Crafts!";
        String snippet = "Welcome " + user.getName() + " to ShopVibe India. Your journey into authentic craftsmanship begins.";
        String htmlBody = buildWelcomeHtml(user);

        dispatchMimeMessage(user.getEmail(), subject, "WELCOME", htmlBody, snippet);
    }

    @Async
    public void sendOrderConfirmationEmail(Order order) {
        if (order == null || order.getUser() == null || order.getUser().getEmail() == null) return;

        String recipient = order.getUser().getEmail();
        String subject = "Order Confirmed: #" + order.getOrderNumber() + " — ShopVibe";
        String snippet = "Order #" + order.getOrderNumber() + " confirmed for ₹" + order.getTotalAmount() + " with " + order.getItems().size() + " item(s).";
        String htmlBody = buildOrderConfirmationHtml(order);

        dispatchMimeMessage(recipient, subject, "ORDER_CONFIRMATION", htmlBody, snippet);
    }

    @Async
    public void sendOrderStatusUpdateEmail(Order order, OrderStatus status, String trackingCarrier, String trackingNumber) {
        if (order == null || order.getUser() == null || order.getUser().getEmail() == null) return;

        String recipient = order.getUser().getEmail();
        String subject = "Order #" + order.getOrderNumber() + " Status: " + status;
        String snippet = "Order #" + order.getOrderNumber() + " is now " + status + (trackingCarrier != null ? " via " + trackingCarrier : "") + ".";
        String htmlBody = buildOrderStatusUpdateHtml(order, status, trackingCarrier, trackingNumber);

        dispatchMimeMessage(recipient, subject, "ORDER_STATUS_UPDATE", htmlBody, snippet);
    }

    @Async
    public void sendOrderCancellationEmail(Order order, String reason) {
        if (order == null || order.getUser() == null || order.getUser().getEmail() == null) return;

        String recipient = order.getUser().getEmail();
        String subject = "Order Cancelled: #" + order.getOrderNumber();
        String snippet = "Order #" + order.getOrderNumber() + " has been cancelled. Reason: " + (reason != null ? reason : "Customer request") + ".";
        String htmlBody = buildOrderCancellationHtml(order, reason);

        dispatchMimeMessage(recipient, subject, "ORDER_CANCELLED", htmlBody, snippet);
    }

    public void sendPasswordResetOtpEmail(User user, String otp, int expiryMinutes) {
        if (user == null || user.getEmail() == null) return;

        String recipient = user.getEmail();
        String subject = otp + " is your ShopVibe password reset verification code";
        String snippet = "6-digit password reset verification code dispatched to " + recipient + " (expires in " + expiryMinutes + " minutes).";
        String htmlBody = buildPasswordResetOtpHtml(user, otp, expiryMinutes);

        if (mailSender == null || !mailEnabled) {
            log.info("[DEV OTP PREVIEW] To: {} | 6-Digit OTP: {} (expires in {} minutes)", recipient, otp, expiryMinutes);
        }

        EmailLog result = dispatchMimeMessage(recipient, subject, "PASSWORD_RESET_OTP", htmlBody, snippet);
        if ("FAILED".equals(result.getStatus())) {
            throw new BadRequestException("Could not send verification email: " +
                    (result.getErrorMessage() != null ? result.getErrorMessage() : "SMTP delivery failed"));
        }
    }

    @Async
    public void sendPasswordResetSuccessEmail(User user) {
        if (user == null || user.getEmail() == null) return;

        String recipient = user.getEmail();
        String subject = "Security Alert: Your ShopVibe password was reset";
        String snippet = "Password reset completed for " + recipient + ".";
        String htmlBody = buildPasswordResetSuccessHtml(user);

        dispatchMimeMessage(recipient, subject, "PASSWORD_RESET_SUCCESS", htmlBody, snippet);
    }

    public EmailLog sendTestEmail(String to, String subject, String content) {
        String snippet = "Manual test email dispatch: " + (content.length() > 80 ? content.substring(0, 80) + "..." : content);
        String htmlBody = buildSimpleNotificationHtml("ShopVibe System Test", subject, content);
        return dispatchMimeMessage(to, subject, "TEST", htmlBody, snippet);
    }

    @Transactional
    public EmailLog dispatchMimeMessage(String to, String subject, String templateType, String htmlBody, String snippet) {
        String status = "SIMULATED_DEV";
        String errorMessage = null;

        if (mailSender != null && mailEnabled) {
            try {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
                helper.setFrom(fromAddress, "ShopVibe India");
                helper.setTo(to);
                helper.setSubject(subject);
                helper.setText(htmlBody, true);

                mailSender.send(message);
                status = "SENT";
                log.info("Email successfully sent to {} with subject: '{}'", to, subject);
            } catch (Exception e) {
                status = "FAILED";
                errorMessage = e.getMessage();
                log.error("Failed to transmit email via SMTP to {}: {}", to, e.getMessage(), e);
            }
        } else {
            // Simulated development / testing mode
            log.warn("[SIMULATED EMAIL DISPATCH] JavaMailSender configured={}, app.mail.enabled={}. Skipping SMTP for {} ('{}').",
                    mailSender != null, mailEnabled, to, subject);
            status = "SIMULATED_DEV";
        }

        EmailLog emailLog = new EmailLog(to, subject, templateType, status, snippet, errorMessage);
        return emailLogRepository.save(emailLog);
    }

    // ==================== HTML TEMPLATE BUILDERS ====================

    private String buildWelcomeHtml(User user) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8">
                <style>
                    body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; background-color: #f8fafc; margin: 0; padding: 20px; color: #1e293b; }
                    .card { max-width: 600px; margin: 0 auto; background: #ffffff; border-radius: 12px; border: 1px solid #e2e8f0; overflow: hidden; box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.05); }
                    .header { background: linear-gradient(135deg, #4f46e5 0%%, #7c3aed 100%%); padding: 32px 24px; text-align: center; color: #ffffff; }
                    .header h1 { margin: 0; font-size: 24px; font-weight: 700; letter-spacing: -0.5px; }
                    .header p { margin: 6px 0 0 0; opacity: 0.9; font-size: 14px; }
                    .content { padding: 32px 24px; line-height: 1.6; font-size: 15px; }
                    .banner { background-color: #eef2ff; border: 1px dashed #6366f1; border-radius: 8px; padding: 16px; margin: 20px 0; text-align: center; }
                    .coupon-code { font-size: 18px; font-weight: 800; color: #4338ca; letter-spacing: 2px; }
                    .footer { background: #f1f5f9; padding: 20px; text-align: center; font-size: 12px; color: #64748b; }
                </style>
            </head>
            <body>
                <div class="card">
                    <div class="header">
                        <h1>✨ Welcome to ShopVibe</h1>
                        <p>India's Curated Artisan & Modern Marketplace</p>
                    </div>
                    <div class="content">
                        <p>Namaste <strong>%s</strong>,</p>
                        <p>Thank you for creating your account with <strong>ShopVibe</strong>. We are thrilled to connect you with handcrafted apparel, ethnic home decor, and premium modern lifestyle essentials directly from India's finest artisans.</p>
                        
                        <div class="banner">
                            <p style="margin: 0 0 6px 0; font-size: 13px; color: #475569;">SPECIAL WELCOME GIFT FOR YOU</p>
                            <span class="coupon-code">FESTIVE20</span>
                            <p style="margin: 6px 0 0 0; font-size: 12px; color: #64748b;">Enjoy 20%% off your first order over ₹500 (up to ₹300 savings)!</p>
                        </div>

                        <p>Browse thousands of verified products with fast delivery across India, 18%% GST invoices, and 100%% secure checkout.</p>
                    </div>
                    <div class="footer">
                        <p>&copy; 2026 ShopVibe India Technologies Private Limited. All rights reserved.<br>
                        Need assistance? Reach us at support@shopvibe.com</p>
                    </div>
                </div>
            </body>
            </html>
        """.formatted(user.getName());
    }

    private String buildOrderConfirmationHtml(Order order) {
        StringBuilder itemsHtml = new StringBuilder();
        if (order.getItems() != null) {
            for (OrderItem item : order.getItems()) {
                itemsHtml.append("""
                    <tr style="border-bottom: 1px solid #f1f5f9;">
                        <td style="padding: 12px 8px; vertical-align: top;">
                            <div style="font-weight: 600; font-size: 14px; color: #1e293b;">%s</div>
                            %s
                            <div style="font-size: 11px; color: #94a3b8;">SKU: %s</div>
                        </td>
                        <td style="padding: 12px 8px; text-align: center; color: #475569;">%d</td>
                        <td style="padding: 12px 8px; text-align: right; color: #475569;">₹%s</td>
                        <td style="padding: 12px 8px; text-align: right; font-weight: 600; color: #1e293b;">₹%s</td>
                    </tr>
                """.formatted(
                        item.getProductName(),
                        item.getVariantTitle() != null ? "<div style='font-size: 12px; color: #64748b;'>Variant: " + item.getVariantTitle() + "</div>" : "",
                        item.getProductSku() != null ? item.getProductSku() : "N/A",
                        item.getQuantity(),
                        item.getUnitPrice(),
                        item.getSubtotal()
                ));
            }
        }

        String formattedDate = order.getCreatedAt() != null ? order.getCreatedAt().format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a")) : "Recently placed";

        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8">
                <style>
                    body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; background-color: #f8fafc; margin: 0; padding: 20px; color: #1e293b; }
                    .card { max-width: 650px; margin: 0 auto; background: #ffffff; border-radius: 12px; border: 1px solid #e2e8f0; overflow: hidden; box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.05); }
                    .header { background: linear-gradient(135deg, #059669 0%%, #10b981 100%%); padding: 28px 24px; text-align: center; color: #ffffff; }
                    .header h1 { margin: 0; font-size: 22px; font-weight: 700; }
                    .content { padding: 28px 24px; }
                    .badge { display: inline-block; padding: 4px 10px; border-radius: 9999px; font-size: 12px; font-weight: 700; background: #dcfce7; color: #15803d; }
                    table { width: 100%%; border-collapse: collapse; margin: 16px 0; }
                    th { font-size: 12px; text-transform: uppercase; color: #64748b; font-weight: 600; padding: 8px; border-bottom: 2px solid #e2e8f0; }
                    .summary-row { font-size: 14px; color: #475569; }
                    .total-row { font-size: 16px; font-weight: 800; color: #0f172a; border-top: 2px solid #0f172a; }
                    .address-box { background: #f8fafc; border: 1px solid #e2e8f0; border-radius: 8px; padding: 16px; margin-top: 20px; font-size: 13px; }
                    .footer { background: #f1f5f9; padding: 20px; text-align: center; font-size: 12px; color: #64748b; }
                </style>
            </head>
            <body>
                <div class="card">
                    <div class="header">
                        <h1>🎉 Order Confirmed!</h1>
                        <p style="margin: 4px 0 0 0; opacity: 0.95; font-size: 14px;">Order #%s</p>
                    </div>
                    <div class="content">
                        <div style="display: flex; justify-content: space-between; align-items: center; border-bottom: 1px solid #e2e8f0; padding-bottom: 12px; margin-bottom: 16px;">
                            <div>
                                <span class="badge">CONFIRMED</span>
                                <div style="font-size: 12px; color: #64748b; margin-top: 4px;">Placed on %s</div>
                            </div>
                            <div style="text-align: right; font-size: 13px; color: #475569;">
                                Payment: <strong>%s</strong> (%s)
                            </div>
                        </div>

                        <p>Hi <strong>%s</strong>, your order has been received and sent to our merchant fulfillment center. We will notify you once your package ships!</p>

                        <table>
                            <thead>
                                <tr>
                                    <th style="text-align: left;">Product</th>
                                    <th style="text-align: center;">Qty</th>
                                    <th style="text-align: right;">Unit Price</th>
                                    <th style="text-align: right;">Amount</th>
                                </tr>
                            </thead>
                            <tbody>
                                %s
                            </tbody>
                            <tfoot>
                                <tr class="summary-row">
                                    <td colspan="3" style="text-align: right; padding: 6px 8px;">Subtotal:</td>
                                    <td style="text-align: right; padding: 6px 8px;">₹%s</td>
                                </tr>
                                <tr class="summary-row" style="color: #16a34a;">
                                    <td colspan="3" style="text-align: right; padding: 6px 8px;">Coupon Discount:</td>
                                    <td style="text-align: right; padding: 6px 8px;">-₹%s</td>
                                </tr>
                                <tr class="summary-row">
                                    <td colspan="3" style="text-align: right; padding: 6px 8px;">GST (18%%):</td>
                                    <td style="text-align: right; padding: 6px 8px;">₹%s</td>
                                </tr>
                                <tr class="summary-row">
                                    <td colspan="3" style="text-align: right; padding: 6px 8px;">Shipping (%s):</td>
                                    <td style="text-align: right; padding: 6px 8px;">₹%s</td>
                                </tr>
                                <tr class="total-row">
                                    <td colspan="3" style="text-align: right; padding: 10px 8px;">Total Payable:</td>
                                    <td style="text-align: right; padding: 10px 8px; color: #4f46e5;">₹%s</td>
                                </tr>
                            </tfoot>
                        </table>

                        <div class="address-box">
                            <strong style="font-size: 14px; color: #1e293b; display: block; margin-bottom: 6px;">📍 Shipping Address</strong>
                            %s<br>
                            %s<br>
                            %s, %s - %s, %s<br>
                            Phone: %s
                        </div>
                    </div>
                    <div class="footer">
                        <p>&copy; 2026 ShopVibe India Technologies Private Limited.<br>
                        Have questions about this order? Reply directly to this email or visit our help center.</p>
                    </div>
                </div>
            </body>
            </html>
        """.formatted(
                order.getOrderNumber(),
                formattedDate,
                order.getPaymentMethod(),
                order.getPaymentStatus(),
                order.getShippingFullName(),
                itemsHtml.toString(),
                order.getSubtotal(),
                order.getDiscountAmount() != null ? order.getDiscountAmount() : "0.00",
                order.getTaxAmount(),
                order.getDeliveryMethod(),
                order.getShippingAmount(),
                order.getTotalAmount(),
                order.getShippingFullName(),
                order.getShippingStreetAddress(),
                order.getShippingCity(),
                order.getShippingState(),
                order.getShippingPostalCode(),
                order.getShippingCountry(),
                order.getShippingPhone()
        );
    }

    private String buildOrderStatusUpdateHtml(Order order, OrderStatus status, String trackingCarrier, String trackingNumber) {
        String statusDescription = switch (status) {
            case PROCESSING -> "Our fulfillment team is currently packaging and preparing your items for handover.";
            case SHIPPED -> "Your package has been dispatched from our regional hub and is on its way to your destination city.";
            case OUT_FOR_DELIVERY -> "The delivery courier is on the road today! Keep your contact phone handy.";
            case DELIVERED -> "Your package has arrived! We hope you love your new purchase from ShopVibe.";
            default -> "Your order status has transitioned to " + status + ".";
        };

        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8">
                <style>
                    body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; background-color: #f8fafc; margin: 0; padding: 20px; color: #1e293b; }
                    .card { max-width: 600px; margin: 0 auto; background: #ffffff; border-radius: 12px; border: 1px solid #e2e8f0; overflow: hidden; box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.05); }
                    .header { background: #3b82f6; padding: 28px 24px; text-align: center; color: #ffffff; }
                    .content { padding: 28px 24px; line-height: 1.6; }
                    .status-pill { display: inline-block; padding: 6px 14px; border-radius: 9999px; font-weight: 800; font-size: 14px; background: #dbeafe; color: #1d4ed8; }
                    .tracking-card { background: #f0fdf4; border: 1px solid #bbf7d0; border-radius: 8px; padding: 16px; margin: 20px 0; }
                    .footer { background: #f1f5f9; padding: 20px; text-align: center; font-size: 12px; color: #64748b; }
                </style>
            </head>
            <body>
                <div class="card">
                    <div class="header">
                        <h1 style="margin: 0; font-size: 22px;">📦 Order Status Update</h1>
                        <p style="margin: 4px 0 0 0; opacity: 0.9; font-size: 14px;">Order #%s</p>
                    </div>
                    <div class="content">
                        <p>Hi <strong>%s</strong>,</p>
                        <p>There is an update on your order status:</p>
                        
                        <div style="text-align: center; margin: 20px 0;">
                            <span class="status-pill">%s</span>
                        </div>

                        <p>%s</p>

                        %s

                        <p style="margin-top: 24px; font-size: 14px; color: #64748b;">
                            Delivering to: %s, %s - %s
                        </p>
                    </div>
                    <div class="footer">
                        <p>&copy; 2026 ShopVibe India Technologies Private Limited.</p>
                    </div>
                </div>
            </body>
            </html>
        """.formatted(
                order.getOrderNumber(),
                order.getShippingFullName(),
                status,
                statusDescription,
                trackingCarrier != null ? "<div class='tracking-card'><strong>Carrier:</strong> " + trackingCarrier + "<br><strong>Tracking Number:</strong> " + trackingNumber + "</div>" : "",
                order.getShippingCity(),
                order.getShippingState(),
                order.getShippingPostalCode()
        );
    }

    private String buildOrderCancellationHtml(Order order, String reason) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8">
                <style>
                    body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; background-color: #f8fafc; margin: 0; padding: 20px; color: #1e293b; }
                    .card { max-width: 600px; margin: 0 auto; background: #ffffff; border-radius: 12px; border: 1px solid #e2e8f0; overflow: hidden; }
                    .header { background: #ef4444; padding: 28px 24px; text-align: center; color: #ffffff; }
                    .content { padding: 28px 24px; line-height: 1.6; }
                    .footer { background: #f1f5f9; padding: 20px; text-align: center; font-size: 12px; color: #64748b; }
                </style>
            </head>
            <body>
                <div class="card">
                    <div class="header">
                        <h1 style="margin: 0; font-size: 22px;">Order Cancelled</h1>
                        <p style="margin: 4px 0 0 0; opacity: 0.9; font-size: 14px;">Order #%s</p>
                    </div>
                    <div class="content">
                        <p>Hi <strong>%s</strong>,</p>
                        <p>Your order <strong>#%s</strong> for the amount of <strong>₹%s</strong> has been cancelled.</p>
                        <p><strong>Reason:</strong> %s</p>
                        <p>If you made a payment via Razorpay or Card, your full refund will be automatically credited to your original payment source within 3-5 business days.</p>
                    </div>
                    <div class="footer">
                        <p>&copy; 2026 ShopVibe India Technologies Private Limited.</p>
                    </div>
                </div>
            </body>
            </html>
        """.formatted(
                order.getOrderNumber(),
                order.getShippingFullName(),
                order.getOrderNumber(),
                order.getTotalAmount(),
                reason != null ? reason : "Customer initiated cancellation"
        );
    }

    private String buildSimpleNotificationHtml(String title, String heading, String message) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8">
                <style>
                    body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; background-color: #f8fafc; margin: 0; padding: 20px; color: #1e293b; }
                    .card { max-width: 600px; margin: 0 auto; background: #ffffff; border-radius: 12px; border: 1px solid #e2e8f0; overflow: hidden; }
                    .header { background: #4f46e5; padding: 24px; text-align: center; color: #ffffff; }
                    .content { padding: 24px; line-height: 1.6; }
                    .footer { background: #f1f5f9; padding: 16px; text-align: center; font-size: 12px; color: #64748b; }
                </style>
            </head>
            <body>
                <div class="card">
                    <div class="header">
                        <h2 style="margin: 0;">%s</h2>
                    </div>
                    <div class="content">
                        <h3>%s</h3>
                        <p>%s</p>
                    </div>
                    <div class="footer">
                        <p>&copy; 2026 ShopVibe India Technologies Private Limited.</p>
                    </div>
                </div>
            </body>
            </html>
        """.formatted(title, heading, message);
    }

    private String buildPasswordResetOtpHtml(User user, String otp, int expiryMinutes) {
        String safeName = escapeHtml(user.getName() != null ? user.getName() : "Customer");
        String safeEmail = escapeHtml(user.getEmail());
        String formattedTime = java.time.ZonedDateTime.now(java.time.ZoneId.of("Asia/Kolkata"))
                .format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a z"));

        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>Password Reset Verification Code</title>
            </head>
            <body style="margin: 0; padding: 0; background-color: #f1f5f9; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; color: #0f172a; -webkit-font-smoothing: antialiased;">
                <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" border="0" style="background-color: #f1f5f9; padding: 32px 16px;">
                    <tr>
                        <td align="center">
                            <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" border="0" style="max-width: 580px; background-color: #ffffff; border: 1px solid #e2e8f0; border-radius: 14px; overflow: hidden; box-shadow: 0 4px 16px rgba(15, 23, 42, 0.05);">
                                <!-- Brand Header -->
                                <tr>
                                    <td style="background-color: #0f172a; padding: 24px 32px; border-bottom: 3px solid #2563eb;">
                                        <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" border="0">
                                            <tr>
                                                <td style="font-size: 20px; font-weight: 800; color: #ffffff; letter-spacing: -0.02em;">
                                                    ShopVibe
                                                </td>
                                                <td align="right" style="font-size: 12px; font-weight: 600; color: #93c5fd; text-transform: uppercase; letter-spacing: 0.08em;">
                                                    Account Security
                                                </td>
                                            </tr>
                                        </table>
                                    </td>
                                </tr>

                                <!-- Main Body -->
                                <tr>
                                    <td style="padding: 32px;">
                                        <h1 style="margin: 0 0 12px 0; font-size: 20px; font-weight: 700; color: #0f172a;">
                                            Reset your password
                                        </h1>
                                        <p style="margin: 0 0 16px 0; font-size: 15px; line-height: 1.6; color: #334155;">
                                            Hi <strong>%s</strong>,
                                        </p>
                                        <p style="margin: 0 0 24px 0; font-size: 15px; line-height: 1.6; color: #334155;">
                                            We received a request to reset the password for your ShopVibe account (<strong>%s</strong>). Enter the 6-digit verification code below on the password reset page to continue:
                                        </p>

                                        <!-- 6-Digit OTP Container -->
                                        <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" border="0" style="margin: 0 0 24px 0;">
                                            <tr>
                                                <td align="center" style="background-color: #f8fafc; border: 1.5px solid #cbd5e1; border-radius: 12px; padding: 24px 16px;">
                                                    <div style="font-size: 11px; font-weight: 700; text-transform: uppercase; letter-spacing: 0.12em; color: #64748b; margin-bottom: 10px;">
                                                        One-Time Verification Code
                                                    </div>
                                                    <div style="font-family: 'SFMono-Regular', Consolas, 'Liberation Mono', Menlo, monospace; font-size: 36px; font-weight: 800; letter-spacing: 10px; color: #0f172a; line-height: 1.2; padding-left: 10px;">
                                                        %s
                                                    </div>
                                                    <div style="margin-top: 12px; font-size: 13px; font-weight: 600; color: #b45309;">
                                                        Valid for %d minutes · Single-use only
                                                    </div>
                                                </td>
                                            </tr>
                                        </table>

                                        <!-- Security Notice Box -->
                                        <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" border="0" style="background-color: #fffbeb; border-left: 4px solid #f59e0b; border-radius: 6px; margin-bottom: 24px;">
                                            <tr>
                                                <td style="padding: 14px 16px; font-size: 13px; line-height: 1.55; color: #78350f;">
                                                    <strong>Security reminder:</strong> Never share this verification code with anyone. ShopVibe representatives will never call, text, or email you asking for your OTP.
                                                </td>
                                            </tr>
                                        </table>

                                        <p style="margin: 0 0 8px 0; font-size: 13px; line-height: 1.6; color: #64748b;">
                                            <strong>Requested at:</strong> %s
                                        </p>
                                        <p style="margin: 0; font-size: 13px; line-height: 1.6; color: #64748b;">
                                            If you did not request a password reset, no action is needed and your account remains secure.
                                        </p>
                                    </td>
                                </tr>

                                <!-- Authentic Footer -->
                                <tr>
                                    <td style="background-color: #f8fafc; border-top: 1px solid #e2e8f0; padding: 20px 32px; text-align: center;">
                                        <p style="margin: 0 0 6px 0; font-size: 12px; font-weight: 600; color: #475569;">
                                            ShopVibe India · Account Protection Team
                                        </p>
                                        <p style="margin: 0; font-size: 11px; line-height: 1.5; color: #94a3b8;">
                                            This is an automated security notification sent to %s. Need help? Contact support@shopvibe.com.
                                        </p>
                                    </td>
                                </tr>
                            </table>
                        </td>
                    </tr>
                </table>
            </body>
            </html>
        """.formatted(safeName, safeEmail, otp, expiryMinutes, formattedTime, safeEmail);
    }

    private String buildPasswordResetSuccessHtml(User user) {
        String safeName = escapeHtml(user.getName() != null ? user.getName() : "Customer");
        String safeEmail = escapeHtml(user.getEmail());
        String formattedTime = java.time.ZonedDateTime.now(java.time.ZoneId.of("Asia/Kolkata"))
                .format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a z"));

        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>Password Changed Confirmation</title>
            </head>
            <body style="margin: 0; padding: 0; background-color: #f1f5f9; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; color: #0f172a;">
                <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" border="0" style="background-color: #f1f5f9; padding: 32px 16px;">
                    <tr>
                        <td align="center">
                            <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" border="0" style="max-width: 580px; background-color: #ffffff; border: 1px solid #e2e8f0; border-radius: 14px; overflow: hidden;">
                                <tr>
                                    <td style="background-color: #0f172a; padding: 24px 32px; border-bottom: 3px solid #16a34a;">
                                        <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" border="0">
                                            <tr>
                                                <td style="font-size: 20px; font-weight: 800; color: #ffffff;">ShopVibe</td>
                                                <td align="right" style="font-size: 12px; font-weight: 600; color: #86efac; text-transform: uppercase; letter-spacing: 0.08em;">Security Confirmation</td>
                                            </tr>
                                        </table>
                                    </td>
                                </tr>
                                <tr>
                                    <td style="padding: 32px;">
                                        <h1 style="margin: 0 0 12px 0; font-size: 20px; font-weight: 700; color: #0f172a;">Your password has been updated</h1>
                                        <p style="margin: 0 0 16px 0; font-size: 15px; line-height: 1.6; color: #334155;">Hi <strong>%s</strong>,</p>
                                        <p style="margin: 0 0 18px 0; font-size: 15px; line-height: 1.6; color: #334155;">
                                            This confirms that the password for your ShopVibe account (<strong>%s</strong>) was successfully changed on <strong>%s</strong>. All previous active sessions have been signed out for your protection.
                                        </p>
                                        <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" border="0" style="background-color: #fef2f2; border-left: 4px solid #ef4444; border-radius: 6px;">
                                            <tr>
                                                <td style="padding: 14px 16px; font-size: 13px; line-height: 1.55; color: #991b1b;">
                                                    <strong>Didn't make this change?</strong> Contact <strong>support@shopvibe.com</strong> immediately so our security team can lock and recover your account.
                                                </td>
                                            </tr>
                                        </table>
                                    </td>
                                </tr>
                                <tr>
                                    <td style="background-color: #f8fafc; border-top: 1px solid #e2e8f0; padding: 18px 32px; text-align: center; font-size: 11px; color: #94a3b8;">
                                        &copy; 2026 ShopVibe India · Account Protection Team
                                    </td>
                                </tr>
                            </table>
                        </td>
                    </tr>
                </table>
            </body>
            </html>
        """.formatted(safeName, safeEmail, formattedTime);
    }

    private String escapeHtml(String input) {
        if (input == null) return "";
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
