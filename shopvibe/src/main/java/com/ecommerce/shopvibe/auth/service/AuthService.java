package com.ecommerce.shopvibe.auth.service;

import com.ecommerce.shopvibe.auth.dto.*;
import com.ecommerce.shopvibe.auth.model.PasswordResetOtp;
import com.ecommerce.shopvibe.auth.model.RefreshToken;
import com.ecommerce.shopvibe.auth.repository.PasswordResetOtpRepository;
import com.ecommerce.shopvibe.auth.repository.RefreshTokenRepository;
import com.ecommerce.shopvibe.common.exception.BadRequestException;
import com.ecommerce.shopvibe.common.exception.ResourceNotFoundException;
import com.ecommerce.shopvibe.common.security.CustomUserDetails;
import com.ecommerce.shopvibe.common.security.JwtService;
import com.ecommerce.shopvibe.user.model.AuthProvider;
import com.ecommerce.shopvibe.user.model.Role;
import com.ecommerce.shopvibe.user.model.User;
import com.ecommerce.shopvibe.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class AuthService {

    private static final int OTP_EXPIRY_MINUTES = 5;
    private static final int MAX_OTP_ATTEMPTS = 5;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetOtpRepository passwordResetOtpRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final com.ecommerce.shopvibe.email.service.EmailService emailService;
    private final GoogleTokenVerifierService googleTokenVerifierService;

    @Value("${jwt.refresh-expiration:604800000}")
    private long refreshExpiration;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordResetOtpRepository passwordResetOtpRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuthenticationManager authenticationManager,
            com.ecommerce.shopvibe.email.service.EmailService emailService,
            GoogleTokenVerifierService googleTokenVerifierService
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetOtpRepository = passwordResetOtpRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.emailService = emailService;
        this.googleTokenVerifierService = googleTokenVerifierService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new BadRequestException("An account with email " + normalizedEmail + " already exists.");
        }

        Role assignedRole = request.getRole() != null ? request.getRole() : Role.CUSTOMER;
        // Restrict self-registration as ADMIN for security
        if (assignedRole == Role.ADMIN) {
            assignedRole = Role.CUSTOMER;
        }

        User user = new User(
                request.getName().trim(),
                normalizedEmail,
                passwordEncoder.encode(request.getPassword()),
                assignedRole
        );

        User savedUser = userRepository.save(user);

        CustomUserDetails userDetails = new CustomUserDetails(savedUser);
        String accessToken = jwtService.generateToken(userDetails, savedUser.getId(), savedUser.getRole().name());
        RefreshToken refreshToken = createRefreshToken(savedUser);

        try {
            emailService.sendWelcomeEmail(savedUser);
        } catch (Exception e) {
            // Asynchronous email dispatch error should never fail registration
        }

        return new AuthResponse(
                accessToken,
                refreshToken.getToken(),
                UserSummaryResponse.fromEntity(savedUser)
        );
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        userRepository.findByEmail(normalizedEmail).ifPresent(existingUser -> {
            if (existingUser.getPassword() == null || existingUser.getPassword().isBlank()) {
                throw new BadRequestException("This account uses Google Sign-In. Please click 'Continue with Google' to sign in.");
            }
        });

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword())
        );

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + normalizedEmail));

        CustomUserDetails userDetails = new CustomUserDetails(user);
        String accessToken = jwtService.generateToken(userDetails, user.getId(), user.getRole().name());
        RefreshToken refreshToken = createRefreshToken(user);

        return new AuthResponse(
                accessToken,
                refreshToken.getToken(),
                UserSummaryResponse.fromEntity(user)
        );
    }

    public GoogleConfigResponse getGoogleConfig() {
        return new GoogleConfigResponse(
                googleTokenVerifierService.getClientId(),
                googleTokenVerifierService.isConfigured()
        );
    }

    @Transactional
    public AuthResponse authenticateWithGoogle(GoogleAuthRequest request) {
        GoogleTokenPayload payload = googleTokenVerifierService.verify(request.getIdToken());
        User user = userRepository.findByEmail(payload.email()).orElse(null);
        boolean isNewUser = false;

        if (user == null) {
            isNewUser = true;
            Role assignedRole = request.getRole() != null ? request.getRole() : Role.CUSTOMER;
            if (assignedRole == Role.ADMIN) {
                assignedRole = Role.CUSTOMER;
            }

            user = new User(
                    payload.name(),
                    payload.email(),
                    assignedRole,
                    AuthProvider.GOOGLE,
                    payload.sub(),
                    payload.picture()
            );
            user = userRepository.save(user);
        } else {
            boolean dirty = false;
            if (user.getProviderId() == null || user.getProviderId().isBlank()) {
                user.setProviderId(payload.sub());
                dirty = true;
            }
            if ((user.getAvatarUrl() == null || user.getAvatarUrl().isBlank()) && payload.picture() != null) {
                user.setAvatarUrl(payload.picture());
                dirty = true;
            }
            if (dirty) {
                user = userRepository.save(user);
            }
        }

        if (isNewUser) {
            try {
                emailService.sendWelcomeEmail(user);
            } catch (Exception ignored) {
                // Asynchronous email dispatch error should never fail Google signup
            }
        }

        CustomUserDetails userDetails = new CustomUserDetails(user);
        String accessToken = jwtService.generateToken(userDetails, user.getId(), user.getRole().name());
        RefreshToken refreshToken = createRefreshToken(user);

        return new AuthResponse(
                accessToken,
                refreshToken.getToken(),
                UserSummaryResponse.fromEntity(user)
        );
    }

    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        RefreshToken tokenEntity = refreshTokenRepository.findByToken(request.getRefreshToken())
                .orElseThrow(() -> new BadRequestException("Invalid refresh token"));

        if (tokenEntity.isRevoked() || tokenEntity.getExpiryDate().isBefore(Instant.now())) {
            refreshTokenRepository.delete(tokenEntity);
            throw new BadRequestException("Refresh token has expired or been revoked. Please log in again.");
        }

        User user = tokenEntity.getUser();
        CustomUserDetails userDetails = new CustomUserDetails(user);
        String newAccessToken = jwtService.generateToken(userDetails, user.getId(), user.getRole().name());

        // Rotate refresh token
        refreshTokenRepository.delete(tokenEntity);
        RefreshToken newRefreshToken = createRefreshToken(user);

        return new AuthResponse(
                newAccessToken,
                newRefreshToken.getToken(),
                UserSummaryResponse.fromEntity(user)
        );
    }

    @Transactional
    public MessageResponse logout(String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            refreshTokenRepository.findByToken(refreshToken).ifPresent(refreshTokenRepository::delete);
        }
        return new MessageResponse("Successfully logged out");
    }

    @Transactional(readOnly = true)
    public UserSummaryResponse getCurrentUser(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return UserSummaryResponse.fromEntity(user);
    }

    @Transactional
    public OtpResponse requestPasswordResetOtp(ForgotPasswordRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("No ShopVibe account found with email: " + normalizedEmail));

        Instant now = Instant.now();
        passwordResetOtpRepository.invalidateAllActiveOtpsForUser(user, now);

        String otp = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
        String otpHash = passwordEncoder.encode(otp);
        Instant expiresAt = now.plus(OTP_EXPIRY_MINUTES, ChronoUnit.MINUTES);

        PasswordResetOtp otpEntity = new PasswordResetOtp(user, otpHash, expiresAt);
        passwordResetOtpRepository.save(otpEntity);

        try {
            emailService.sendPasswordResetOtpEmail(user, otp, OTP_EXPIRY_MINUTES);
        } catch (BadRequestException ex) {
            throw ex;
        } catch (Exception ignored) {
            // Non-SMTP errors should not prevent OTP persistence
        }

        return new OtpResponse(
                "A 6-digit verification code has been sent to " + normalizedEmail + ". It expires in 5 minutes.",
                OTP_EXPIRY_MINUTES * 60L,
                normalizedEmail
        );
    }

    @Transactional(noRollbackFor = BadRequestException.class)
    public MessageResponse verifyPasswordResetOtp(VerifyOtpRequest request) {
        validateActiveOtp(request.getEmail(), request.getOtp());
        return new MessageResponse("OTP verified successfully. Please set your new password.");
    }

    @Transactional(noRollbackFor = BadRequestException.class)
    public MessageResponse resetPassword(ResetPasswordRequest request) {
        PasswordResetOtp otpEntity = validateActiveOtp(request.getEmail(), request.getOtp());
        User user = otpEntity.getUser();

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        // Immediately expire/consume the OTP once successfully used
        Instant now = Instant.now();
        otpEntity.setUsed(true);
        otpEntity.setUsedAt(now);
        passwordResetOtpRepository.save(otpEntity);
        passwordResetOtpRepository.invalidateAllActiveOtpsForUser(user, now);

        // Revoke active refresh tokens for security
        refreshTokenRepository.deleteByUser(user);

        try {
            emailService.sendPasswordResetSuccessEmail(user);
        } catch (Exception ignored) {}

        return new MessageResponse("Password has been reset successfully. You can now sign in with your new password.");
    }

    @Transactional
    public MessageResponse changePassword(String email, ChangePasswordRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (user.getPassword() == null || user.getPassword().isBlank()) {
            throw new BadRequestException("Your account uses Google Sign-In and does not have a local password yet. Use 'Forgot password?' on the Sign In page to set a password via email OTP.");
        }

        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("New password and confirm password do not match.");
        }

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect.");
        }

        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new BadRequestException("New password must be different from your current password.");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        try {
            emailService.sendPasswordResetSuccessEmail(user);
        } catch (Exception ignored) {}

        return new MessageResponse("Your password has been changed successfully.");
    }

    private PasswordResetOtp validateActiveOtp(String rawEmail, String rawOtp) {
        String normalizedEmail = rawEmail.trim().toLowerCase();
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("No ShopVibe account found with email: " + normalizedEmail));

        PasswordResetOtp otpEntity = passwordResetOtpRepository.findTopByUserOrderByCreatedAtDesc(user)
                .orElseThrow(() -> new BadRequestException("No password reset OTP was requested. Please request a new code."));

        if (otpEntity.isUsed()) {
            throw new BadRequestException("This OTP has already been used or invalidated. Please request a new OTP.");
        }

        if (otpEntity.isExpired()) {
            otpEntity.setUsed(true);
            otpEntity.setUsedAt(Instant.now());
            passwordResetOtpRepository.save(otpEntity);
            throw new BadRequestException("Your OTP has expired (5-minute limit). Please click Resend OTP to receive a new code.");
        }

        if (otpEntity.getAttemptCount() >= MAX_OTP_ATTEMPTS) {
            otpEntity.setUsed(true);
            otpEntity.setUsedAt(Instant.now());
            passwordResetOtpRepository.save(otpEntity);
            throw new BadRequestException("Too many incorrect OTP attempts. Please request a new OTP.");
        }

        if (!passwordEncoder.matches(rawOtp.trim(), otpEntity.getOtpHash())) {
            otpEntity.incrementAttempts();
            if (otpEntity.getAttemptCount() >= MAX_OTP_ATTEMPTS) {
                otpEntity.setUsed(true);
                otpEntity.setUsedAt(Instant.now());
            }
            passwordResetOtpRepository.save(otpEntity);
            int remaining = Math.max(0, MAX_OTP_ATTEMPTS - otpEntity.getAttemptCount());
            throw new BadRequestException(remaining > 0
                    ? "Invalid 6-digit OTP. " + remaining + " attempt(s) remaining."
                    : "Invalid 6-digit OTP. Maximum attempts reached; please request a new code.");
        }

        return otpEntity;
    }

    private RefreshToken createRefreshToken(User user) {
        // Delete previous tokens for clean state
        refreshTokenRepository.deleteByUser(user);

        RefreshToken refreshToken = new RefreshToken(
                UUID.randomUUID().toString(),
                Instant.now().plusMillis(refreshExpiration),
                user
        );
        return refreshTokenRepository.save(refreshToken);
    }
}
