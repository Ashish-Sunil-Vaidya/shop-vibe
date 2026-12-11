package com.ecommerce.shopvibe.auth;

import com.ecommerce.shopvibe.auth.dto.*;
import com.ecommerce.shopvibe.auth.model.RefreshToken;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@ExtendWith(MockitoExtension.class)
class GoogleAuthTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private PasswordResetOtpRepository passwordResetOtpRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private EmailService emailService;

    @Mock
    private GoogleTokenVerifierService googleTokenVerifierService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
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
    }

    @Test
    @DisplayName("Should sign up a new customer via Google OAuth, trigger welcome email, and issue JWT tokens")
    void testGoogleSignupNewUser() {
        GoogleTokenPayload payload = new GoogleTokenPayload(
                "google-sub-12345",
                "ananya.sharma@gmail.com",
                true,
                "Ananya Sharma",
                "https://lh3.googleusercontent.com/avatar.png"
        );

        when(googleTokenVerifierService.verify("valid-google-id-token")).thenReturn(payload);
        when(userRepository.findByEmail("ananya.sharma@gmail.com")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(42L);
            return u;
        });
        when(jwtService.generateToken(any(), eq(42L), eq("CUSTOMER"))).thenReturn("shopvibe-jwt-token");
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));

        // Attempted ADMIN escalation should be downgraded to CUSTOMER
        AuthResponse response = authService.authenticateWithGoogle(new GoogleAuthRequest("valid-google-id-token", Role.ADMIN));

        assertThat(response.getAccessToken()).isEqualTo("shopvibe-jwt-token");
        assertThat(response.getUser().getEmail()).isEqualTo("ananya.sharma@gmail.com");
        assertThat(response.getUser().getRole()).isEqualTo(Role.CUSTOMER);
        assertThat(response.getUser().getAuthProvider()).isEqualTo(AuthProvider.GOOGLE);
        assertThat(response.getUser().getAvatarUrl()).isEqualTo("https://lh3.googleusercontent.com/avatar.png");

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getProviderId()).isEqualTo("google-sub-12345");
        assertThat(userCaptor.getValue().getPassword()).isNull();

        verify(emailService).sendWelcomeEmail(any(User.class));
    }

    @Test
    @DisplayName("Should allow Seller role when signing up as SELLER via Google OAuth")
    void testGoogleSignupSellerRole() {
        GoogleTokenPayload payload = new GoogleTokenPayload(
                "google-sub-seller",
                "artisan.studio@gmail.com",
                true,
                "Artisan Studio",
                null
        );

        when(googleTokenVerifierService.verify("seller-token")).thenReturn(payload);
        when(userRepository.findByEmail("artisan.studio@gmail.com")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(55L);
            return u;
        });
        when(jwtService.generateToken(any(), eq(55L), eq("SELLER"))).thenReturn("seller-jwt");
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse response = authService.authenticateWithGoogle(new GoogleAuthRequest("seller-token", Role.SELLER));

        assertThat(response.getUser().getRole()).isEqualTo(Role.SELLER);
    }

    @Test
    @DisplayName("Should log in existing local user with Google OAuth without overwriting role or sending duplicate welcome email")
    void testGoogleLoginExistingUser() {
        User existingUser = new User("Rahul Verma", "rahul@shopvibe.com", "hashedPassword", Role.SELLER);
        existingUser.setId(9L);

        GoogleTokenPayload payload = new GoogleTokenPayload(
                "google-sub-999",
                "rahul@shopvibe.com",
                true,
                "Rahul Verma",
                "https://lh3.googleusercontent.com/rahul.jpg"
        );

        when(googleTokenVerifierService.verify("existing-user-token")).thenReturn(payload);
        when(userRepository.findByEmail("rahul@shopvibe.com")).thenReturn(Optional.of(existingUser));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jwtService.generateToken(any(), eq(9L), eq("SELLER"))).thenReturn("rahul-jwt");
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse response = authService.authenticateWithGoogle(new GoogleAuthRequest("existing-user-token", Role.CUSTOMER));

        assertThat(response.getUser().getRole()).isEqualTo(Role.SELLER);
        assertThat(response.getUser().getAvatarUrl()).isEqualTo("https://lh3.googleusercontent.com/rahul.jpg");
        verify(emailService, never()).sendWelcomeEmail(any());
    }

    @Test
    @DisplayName("Should reject password login with clear message for Google-only accounts")
    void testPasswordLoginRejectedForGoogleOnlyUser() {
        User googleOnlyUser = new User("Meera Nair", "meera@gmail.com", Role.CUSTOMER, AuthProvider.GOOGLE, "sub-1", null);
        when(userRepository.findByEmail("meera@gmail.com")).thenReturn(Optional.of(googleOnlyUser));

        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setEmail("meera@gmail.com");
        loginRequest.setPassword("SomePass@123");

        assertThatThrownBy(() -> authService.login(loginRequest))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Google Sign-In");

        verify(authenticationManager, never()).authenticate(any());
    }

    @Test
    @DisplayName("GoogleTokenVerifierService should validate claims, audience, issuer and expiry")
    void testGoogleTokenVerifierValidation() {
        String clientId = "test-client-123.apps.googleusercontent.com";
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        GoogleTokenVerifierService verifier = new GoogleTokenVerifierService();
        ReflectionTestUtils.setField(verifier, "restClient", builder.build());
        ReflectionTestUtils.setField(verifier, "googleClientId", clientId);

        long futureExp = Instant.now().plusSeconds(3600).getEpochSecond();
        String validJson = """
                {
                  "sub": "10987654321",
                  "email": "Kiran.Rao@gmail.com",
                  "email_verified": "true",
                  "name": "Kiran Rao",
                  "picture": "https://lh3.googleusercontent.com/kiran.jpg",
                  "aud": "%s",
                  "iss": "https://accounts.google.com",
                  "exp": "%d"
                }
                """.formatted(clientId, futureExp);

        server.expect(requestTo("https://oauth2.googleapis.com/tokeninfo?id_token=good-token"))
                .andRespond(withSuccess(validJson, MediaType.APPLICATION_JSON));

        GoogleTokenPayload payload = verifier.verify("good-token");
        assertThat(payload.sub()).isEqualTo("10987654321");
        assertThat(payload.email()).isEqualTo("kiran.rao@gmail.com");
        assertThat(payload.emailVerified()).isTrue();
        assertThat(payload.name()).isEqualTo("Kiran Rao");

        String wrongAudJson = """
                {
                  "sub": "10987654321",
                  "email": "kiran.rao@gmail.com",
                  "email_verified": "true",
                  "aud": "evil-other-client.apps.googleusercontent.com",
                  "iss": "https://accounts.google.com",
                  "exp": "%d"
                }
                """.formatted(futureExp);

        server.expect(requestTo("https://oauth2.googleapis.com/tokeninfo?id_token=wrong-aud-token"))
                .andRespond(withSuccess(wrongAudJson, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> verifier.verify("wrong-aud-token"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("audience mismatch");

        server.verify();
    }
}
