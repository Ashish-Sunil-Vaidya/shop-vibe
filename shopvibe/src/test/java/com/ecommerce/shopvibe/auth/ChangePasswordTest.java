package com.ecommerce.shopvibe.auth;

import com.ecommerce.shopvibe.auth.dto.ChangePasswordRequest;
import com.ecommerce.shopvibe.auth.dto.MessageResponse;
import com.ecommerce.shopvibe.auth.repository.PasswordResetOtpRepository;
import com.ecommerce.shopvibe.auth.repository.RefreshTokenRepository;
import com.ecommerce.shopvibe.auth.service.AuthService;
import com.ecommerce.shopvibe.auth.service.GoogleTokenVerifierService;
import com.ecommerce.shopvibe.common.exception.BadRequestException;
import com.ecommerce.shopvibe.common.security.JwtService;
import com.ecommerce.shopvibe.email.service.EmailService;
import com.ecommerce.shopvibe.user.model.AuthProvider;
import com.ecommerce.shopvibe.user.model.Role;
import com.ecommerce.shopvibe.user.model.User;
import com.ecommerce.shopvibe.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChangePasswordTest {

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
    private User localUser;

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

        localUser = new User("Priya Nair", "priya@shopvibe.com", passwordEncoder.encode("OldPass@123"), Role.CUSTOMER);
        localUser.setId(15L);
    }

    @Test
    @DisplayName("Should successfully update password when current password matches and confirmation matches")
    void testChangePasswordSuccess() {
        when(userRepository.findByEmail("priya@shopvibe.com")).thenReturn(Optional.of(localUser));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        ChangePasswordRequest request = new ChangePasswordRequest("OldPass@123", "NewStrong@2026", "NewStrong@2026");
        MessageResponse response = authService.changePassword("priya@shopvibe.com", request);

        assertThat(response.getMessage()).contains("changed successfully");
        assertThat(passwordEncoder.matches("NewStrong@2026", localUser.getPassword())).isTrue();
        verify(userRepository).save(localUser);
        verify(emailService).sendPasswordResetSuccessEmail(localUser);
    }

    @Test
    @DisplayName("Should reject when current password is incorrect")
    void testChangePasswordWrongCurrentPassword() {
        when(userRepository.findByEmail("priya@shopvibe.com")).thenReturn(Optional.of(localUser));

        ChangePasswordRequest request = new ChangePasswordRequest("WrongPass@999", "NewStrong@2026", "NewStrong@2026");

        assertThatThrownBy(() -> authService.changePassword("priya@shopvibe.com", request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Current password is incorrect");

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should reject when new password and confirm password do not match")
    void testChangePasswordMismatch() {
        when(userRepository.findByEmail("priya@shopvibe.com")).thenReturn(Optional.of(localUser));

        ChangePasswordRequest request = new ChangePasswordRequest("OldPass@123", "NewStrong@2026", "Different@2026");

        assertThatThrownBy(() -> authService.changePassword("priya@shopvibe.com", request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("do not match");

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should reject when new password is identical to current password")
    void testChangePasswordSameAsCurrent() {
        when(userRepository.findByEmail("priya@shopvibe.com")).thenReturn(Optional.of(localUser));

        ChangePasswordRequest request = new ChangePasswordRequest("OldPass@123", "OldPass@123", "OldPass@123");

        assertThatThrownBy(() -> authService.changePassword("priya@shopvibe.com", request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("different from your current password");
    }

    @Test
    @DisplayName("Should reject Google-only users without a local password with helpful guidance")
    void testChangePasswordGoogleOnlyUser() {
        User googleUser = new User("Asha Rao", "asha@gmail.com", Role.CUSTOMER, AuthProvider.GOOGLE, "sub-123", null);
        when(userRepository.findByEmail("asha@gmail.com")).thenReturn(Optional.of(googleUser));

        ChangePasswordRequest request = new ChangePasswordRequest("anything", "NewPass@2026", "NewPass@2026");

        assertThatThrownBy(() -> authService.changePassword("asha@gmail.com", request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Google Sign-In");
    }
}
