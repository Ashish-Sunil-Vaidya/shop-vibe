package com.ecommerce.shopvibe.auth;

import com.ecommerce.shopvibe.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthenticationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Test
    @DisplayName("Should successfully register a new customer and return JWT credentials")
    void testCustomerRegistrationSuccess() throws Exception {
        String uniqueEmail = "user_" + System.currentTimeMillis() + "@test.com";
        String payload = String.format("""
            {
                "name": "Integration Tester",
                "email": "%s",
                "password": "Password@123",
                "role": "CUSTOMER"
            }
        """, uniqueEmail);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isString())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isString())
                .andExpect(jsonPath("$.user.email").value(uniqueEmail))
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"));
    }

    @Test
    @DisplayName("Should reject duplicate email registration with 400 Bad Request")
    void testDuplicateEmailRegistrationRejection() throws Exception {
        // admin@shopvibe.com is already seeded
        String payload = """
            {
                "name": "Imposter User",
                "email": "admin@shopvibe.com",
                "password": "Password@123"
            }
        """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("already exists")));
    }

    @Test
    @DisplayName("Should authenticate seeded user and issue JWT tokens on valid login")
    void testValidLoginSuccess() throws Exception {
        String payload = """
            {
                "email": "admin@shopvibe.com",
                "password": "Admin@123"
            }
        """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isString())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isString())
                .andExpect(jsonPath("$.user.email").value("admin@shopvibe.com"))
                .andExpect(jsonPath("$.user.role").value("ADMIN"));
    }

    @Test
    @DisplayName("Should reject login with incorrect credentials with 4xx status")
    void testInvalidLoginCredentialsRejection() throws Exception {
        String payload = """
            {
                "email": "admin@shopvibe.com",
                "password": "WrongPassword999"
            }
        """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().is4xxClientError());
    }
}
