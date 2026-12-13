package eei6369.controller;

import tools.jackson.databind.ObjectMapper;
import eei6369.dto.AuthResponse;
import eei6369.dto.SigninRequest;
import eei6369.dto.SignupRequest;
import eei6369.dto.UserResponse;
import eei6369.exception.EmailAlreadyExistsException;
import eei6369.exception.InvalidCredentialsException;
import eei6369.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
public class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @Test
    public void signupSuccessReturnsCreated() throws Exception {
        SignupRequest request = new SignupRequest("user@example.com", "securePassword123");
        UserResponse response = new UserResponse(1L, "user@example.com", LocalDateTime.now());

        when(authService.signup(any(SignupRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.email").value("user@example.com"));
    }

    @Test
    public void signupValidationFailureReturnsBadRequest() throws Exception {
        SignupRequest invalidRequest = new SignupRequest("not-an-email", "123");

        mockMvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.email").exists())
                .andExpect(jsonPath("$.validationErrors.password").exists());
    }

    @Test
    public void signupDuplicateEmailReturnsConflict() throws Exception {
        SignupRequest request = new SignupRequest("existing@example.com", "securePassword123");

        when(authService.signup(any(SignupRequest.class)))
                .thenThrow(new EmailAlreadyExistsException("A user with email 'existing@example.com' already exists"));

        mockMvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("A user with email 'existing@example.com' already exists"));
    }

    @Test
    public void signinSuccessReturnsOk() throws Exception {
        SigninRequest request = new SigninRequest("user@example.com", "securePassword123");
        AuthResponse response = new AuthResponse(1L, "user@example.com", "Authentication successful");

        when(authService.signin(any(SigninRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/auth/signin")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(1L))
                .andExpect(jsonPath("$.email").value("user@example.com"))
                .andExpect(jsonPath("$.message").value("Authentication successful"));
    }

    @Test
    public void signinInvalidCredentialsReturnsUnauthorized() throws Exception {
        SigninRequest request = new SigninRequest("user@example.com", "wrongPassword");

        when(authService.signin(any(SigninRequest.class)))
                .thenThrow(new InvalidCredentialsException("Invalid email or password"));

        mockMvc.perform(post("/api/auth/signin")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    public void signinValidationFailureReturnsBadRequest() throws Exception {
        SigninRequest invalidRequest = new SigninRequest("not-an-email", "");

        mockMvc.perform(post("/api/auth/signin")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.email").exists())
                .andExpect(jsonPath("$.validationErrors.password").exists());
    }
}
