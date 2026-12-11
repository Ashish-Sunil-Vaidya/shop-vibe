package com.ecommerce.shopvibe.auth;

import com.ecommerce.shopvibe.auth.dto.ForgotPasswordRequest;
import com.ecommerce.shopvibe.auth.dto.MessageResponse;
import com.ecommerce.shopvibe.auth.dto.OtpResponse;
import com.ecommerce.shopvibe.auth.dto.ResetPasswordRequest;
import com.ecommerce.shopvibe.auth.dto.VerifyOtpRequest;
import com.ecommerce.shopvibe.auth.model.PasswordResetOtp;
import com.ecommerce.shopvibe.auth.repository.PasswordResetOtpRepository;
import com.ecommerce.shopvibe.auth.repository.RefreshTokenRepository;
import com.ecommerce.shopvibe.auth.service.AuthService;
import com.ecommerce.shopvibe.auth.service.GoogleTokenVerifierService;
import com.ecommerce.shopvibe.common.exception.BadRequestException;
import com.ecommerce.shopvibe.common.exception.ResourceNotFoundException;
import com.ecommerce.shopvibe.common.security.JwtService;
import com.ecommerce.shopvibe.email.service.EmailService;
import com.ecommerce.shopvibe.user.model.Role;
import com.ecommerce.shopvibe.user.model.User;
import com.ecommerce.shopvibe.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordResetOtpTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private PasswordResetOtpRepository passwordResetOtpRepository;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private EmailService emailService;

    @Mock
    private GoogleTokenVerifierService googleTokenVerifierService;

    private PasswordEncoder passwordEncoder;
    private AuthService authService;
    private User testUser;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthService(
                userRepository,
                refreshTokenRepository,
                passwordResetOtpRepository,
                passwordEncoder,
                jwtService,
                authenticationManager,
                emailService,
                googleTokenVerifierService
        );
        ReflectionTestUtils.setField(authService, "refreshExpiration", 604800000L);

        testUser = new User("Vikram Joshi", "vikram@shopvibe.com", passwordEncoder.encode("OldPass@123"), Role.CUSTOMER);
        testUser.setId(7L);
    }

    @Test
    @DisplayName("Should generate 6-digit OTP with 5-minute expiry, invalidate old OTPs, and send email")
    void testRequestPasswordResetOtp() {
        when(userRepository.findByEmail("vikram@shopvibe.com")).thenReturn(Optional.of(testUser));
        when(passwordResetOtpRepository.save(any(PasswordResetOtp.class))).thenAnswer(inv -> inv.getArgument(0));

        OtpResponse response = authService.requestPasswordResetOtp(new ForgotPasswordRequest("vikram@shopvibe.com"));

        assertThat(response.getExpiresInSeconds()).isEqualTo(300L);
        assertThat(response.getEmail()).isEqualTo("vikram@shopvibe.com");

        verify(passwordResetOtpRepository).invalidateAllActiveOtpsForUser(eq(testUser), any(Instant.class));

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendPasswordResetOtpEmail(eq(testUser), otpCaptor.capture(), eq(5));

        String sentOtp = otpCaptor.getValue();
        assertThat(sentOtp).matches("^\\d{6}$");

        ArgumentCaptor<PasswordResetOtp> entityCaptor = ArgumentCaptor.forClass(PasswordResetOtp.class);
        verify(passwordResetOtpRepository).save(entityCaptor.capture());

        PasswordResetOtp savedOtp = entityCaptor.getValue();
        assertThat(savedOtp.isUsed()).isFalse();
        assertThat(passwordEncoder.matches(sentOtp, savedOtp.getOtpHash())).isTrue();
        assertThat(savedOtp.getExpiresAt()).isAfter(Instant.now().plus(4, ChronoUnit.MINUTES));
        assertThat(savedOtp.getExpiresAt()).isBeforeOrEqualTo(Instant.now().plus(5, ChronoUnit.MINUTES).plusSeconds(5));
    }

    @Test
    @DisplayName("Should reject OTP request for unknown email")
    void testRequestOtpUnknownEmail() {
        when(userRepository.findByEmail("unknown@shopvibe.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.requestPasswordResetOtp(new ForgotPasswordRequest("unknown@shopvibe.com")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Should reject expired OTP (> 5 minutes) and mark it invalidated")
    void testExpiredOtpRejection() {
        PasswordResetOtp expiredOtp = new PasswordResetOtp(
                testUser,
                passwordEncoder.encode("123456"),
                Instant.now().minusSeconds(10)
        );

        when(userRepository.findByEmail("vikram@shopvibe.com")).thenReturn(Optional.of(testUser));
        when(passwordResetOtpRepository.findTopByUserOrderByCreatedAtDesc(testUser)).thenReturn(Optional.of(expiredOtp));

        assertThatThrownBy(() -> authService.verifyPasswordResetOtp(new VerifyOtpRequest("vikram@shopvibe.com", "123456")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("expired");

        assertThat(expiredOtp.isUsed()).isTrue();
        verify(passwordResetOtpRepository).save(expiredOtp);
    }

    @Test
    @DisplayName("Should reset password, expire OTP immediately on success, reject reuse, and revoke sessions")
    void testResetPasswordConsumesOtpAndPreventsReuse() {
        PasswordResetOtp activeOtp = new PasswordResetOtp(
                testUser,
                passwordEncoder.encode("654321"),
                Instant.now().plus(4, ChronoUnit.MINUTES)
        );

        when(userRepository.findByEmail("vikram@shopvibe.com")).thenReturn(Optional.of(testUser));
        when(passwordResetOtpRepository.findTopByUserOrderByCreatedAtDesc(testUser)).thenReturn(Optional.of(activeOtp));

        // Step 1: Verify OTP passes
        MessageResponse verifyRes = authService.verifyPasswordResetOtp(new VerifyOtpRequest("vikram@shopvibe.com", "654321"));
        assertThat(verifyRes.getMessage()).contains("verified");
        assertThat(activeOtp.isUsed()).isFalse();

        // Step 2: Reset password consumes OTP
        MessageResponse resetRes = authService.resetPassword(new ResetPasswordRequest("vikram@shopvibe.com", "654321", "NewSecure@2026"));
        assertThat(resetRes.getMessage()).contains("reset successfully");
        assertThat(activeOtp.isUsed()).isTrue();
        assertThat(activeOtp.getUsedAt()).isNotNull();
        assertThat(passwordEncoder.matches("NewSecure@2026", testUser.getPassword())).isTrue();

        verify(refreshTokenRepository).deleteByUser(testUser);
        verify(emailService).sendPasswordResetSuccessEmail(testUser);

        // Step 3: Reusing the same OTP must be rejected
        assertThatThrownBy(() -> authService.resetPassword(new ResetPasswordRequest("vikram@shopvibe.com", "654321", "AnotherPass@123")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already been used");
    }

    @Test
    @DisplayName("Should lock OTP after 5 consecutive incorrect attempts")
    void testOtpLockoutAfterMaxAttempts() {
        PasswordResetOtp activeOtp = new PasswordResetOtp(
                testUser,
                passwordEncoder.encode("998877"),
                Instant.now().plus(4, ChronoUnit.MINUTES)
        );

        when(userRepository.findByEmail("vikram@shopvibe.com")).thenReturn(Optional.of(testUser));
        when(passwordResetOtpRepository.findTopByUserOrderByCreatedAtDesc(testUser)).thenReturn(Optional.of(activeOtp));

        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> authService.verifyPasswordResetOtp(new VerifyOtpRequest("vikram@shopvibe.com", "000000")))
                    .isInstanceOf(BadRequestException.class);
        }

        assertThat(activeOtp.getAttemptCount()).isEqualTo(5);
        assertThat(activeOtp.isUsed()).isTrue();
    }
}
