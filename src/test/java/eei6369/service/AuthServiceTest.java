package eei6369.service;

import eei6369.dto.AuthResponse;
import eei6369.dto.SigninRequest;
import eei6369.dto.SignupRequest;
import eei6369.dto.UserResponse;
import eei6369.exception.EmailAlreadyExistsException;
import eei6369.exception.InvalidCredentialsException;
import eei6369.model.User;
import eei6369.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService Unit Tests")
public class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository);
    }

    @Test
    @DisplayName("signup: should hash password, save user, and return UserResponse when email is available")
    void signup_WhenEmailDoesNotExist_SuccessfullyCreatesUser() {
        // Arrange (Given)
        SignupRequest request = new SignupRequest("user@example.com", "SecretPass123!");
        when(userRepository.existsByEmail("user@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User userToSave = invocation.getArgument(0);
            userToSave.setId(1L);
            return userToSave;
        });

        // Act (When)
        UserResponse response = authService.signup(request);

        // Assert (Then)
        assertNotNull(response);
        assertEquals(1L, response.id());
        assertEquals("user@example.com", response.email());

        // Verify password was hashed before saving, not saved in plain text
        verify(userRepository, times(1)).save(argThat(user ->
                user.getEmail().equals("user@example.com") &&
                !user.getPassword().equals("SecretPass123!") &&
                user.getPassword().startsWith("$2")
        ));
    }

    @Test
    @DisplayName("signup: should throw EmailAlreadyExistsException when email is already registered")
    void signup_WhenEmailAlreadyExists_ThrowsEmailAlreadyExistsException() {
        // Arrange
        SignupRequest request = new SignupRequest("existing@example.com", "Password123!");
        when(userRepository.existsByEmail("existing@example.com")).thenReturn(true);

        // Act & Assert
        EmailAlreadyExistsException exception = assertThrows(
                EmailAlreadyExistsException.class,
                () -> authService.signup(request)
        );

        assertTrue(exception.getMessage().contains("existing@example.com"));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("signin: should return AuthResponse when credentials match")
    void signin_WhenCredentialsAreValid_ReturnsAuthResponse() {
        // Arrange
        String rawPassword = "CorrectPassword123!";
        String encodedPassword = new BCryptPasswordEncoder().encode(rawPassword);
        User existingUser = new User("user@example.com", encodedPassword);
        existingUser.setId(10L);

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(existingUser));

        SigninRequest request = new SigninRequest("user@example.com", rawPassword);

        // Act
        AuthResponse response = authService.signin(request);

        // Assert
        assertNotNull(response);
        assertEquals(10L, response.userId());
        assertEquals("user@example.com", response.email());
        assertEquals("Authentication successful", response.message());
    }

    @Test
    @DisplayName("signin: should throw InvalidCredentialsException when email is not found")
    void signin_WhenUserNotFound_ThrowsInvalidCredentialsException() {
        // Arrange
        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        SigninRequest request = new SigninRequest("unknown@example.com", "AnyPassword123!");

        // Act & Assert
        InvalidCredentialsException exception = assertThrows(
                InvalidCredentialsException.class,
                () -> authService.signin(request)
        );

        assertEquals("Invalid email or password", exception.getMessage());
    }

    @Test
    @DisplayName("signin: should throw InvalidCredentialsException when password does not match")
    void signin_WhenPasswordIsIncorrect_ThrowsInvalidCredentialsException() {
        // Arrange
        String encodedPassword = new BCryptPasswordEncoder().encode("RealPassword123!");
        User existingUser = new User("user@example.com", encodedPassword);
        existingUser.setId(10L);

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(existingUser));

        SigninRequest request = new SigninRequest("user@example.com", "WrongPassword999!");

        // Act & Assert
        InvalidCredentialsException exception = assertThrows(
                InvalidCredentialsException.class,
                () -> authService.signin(request)
        );

        assertEquals("Invalid email or password", exception.getMessage());
    }
}
