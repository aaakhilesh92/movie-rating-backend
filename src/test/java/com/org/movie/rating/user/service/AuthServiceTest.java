package com.org.movie.rating.user.service;

import com.org.movie.rating.user.dto.LoginRequest;
import com.org.movie.rating.user.dto.RegisterRequest;
import com.org.movie.rating.user.entity.AppUser;
import com.org.movie.rating.user.entity.UserRole;
import com.org.movie.rating.user.exception.EmailAlreadyRegisteredException;
import com.org.movie.rating.user.exception.UsernameAlreadyRegisteredException;
import com.org.movie.rating.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtEncoder jwtEncoder;

    @Mock
    private AppUser user;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, jwtEncoder, 3600);
        lenient().when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(
                Jwt.withTokenValue("access-token").header("alg", "HS256").claim("sub", "12").build());
        lenient().when(user.getId()).thenReturn(12L);
        lenient().when(user.getUsername()).thenReturn("viewer1");
        lenient().when(user.getFirstName()).thenReturn("Alex");
        lenient().when(user.getLastName()).thenReturn("Morgan");
        lenient().when(user.getEmail()).thenReturn("viewer@example.com");
        lenient().when(user.getRole()).thenReturn(UserRole.USER);
    }

    @Test
    void registerNormalizesProfileAndReturnsTokenWithoutUserId() {
        when(userRepository.existsByUsername("viewer1")).thenReturn(false);
        when(userRepository.existsByEmail("viewer@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded-password");
        when(userRepository.save(any(AppUser.class))).thenReturn(user);

        var response = authService.register(new RegisterRequest(
                " Viewer1 ", " Alex ", " Morgan ", " VIEWER@EXAMPLE.COM ", "password123"));

        ArgumentCaptor<AppUser> savedUser = ArgumentCaptor.forClass(AppUser.class);
        verify(userRepository).save(savedUser.capture());
        assertThat(savedUser.getValue().getUsername()).isEqualTo("viewer1");
        assertThat(savedUser.getValue().getFirstName()).isEqualTo("Alex");
        assertThat(savedUser.getValue().getLastName()).isEqualTo("Morgan");
        assertThat(savedUser.getValue().getEmail()).isEqualTo("viewer@example.com");
        assertThat(savedUser.getValue().getPasswordHash()).isEqualTo("encoded-password");
        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.expiresIn()).isEqualTo(3600);
        assertThat(response.user().username()).isEqualTo("viewer1");
        assertThat(response.user().firstName()).isEqualTo("Alex");
        assertThat(response.user().lastName()).isEqualTo("Morgan");
        assertThat(response.user().role()).isEqualTo(UserRole.USER);
    }

    @Test
    void registerRejectsDuplicateUsernameBeforeCheckingEmail() {
        when(userRepository.existsByUsername("viewer1")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest(
                "viewer1", "Alex", "Morgan", "viewer@example.com", "password123")))
                .isInstanceOf(UsernameAlreadyRegisteredException.class);

        verify(userRepository, never()).existsByEmail(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByUsername("viewer1")).thenReturn(false);
        when(userRepository.existsByEmail("viewer@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest(
                "viewer1", "Alex", "Morgan", "viewer@example.com", "password123")))
                .isInstanceOf(EmailAlreadyRegisteredException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void loginNormalizesUsernameAndReturnsTokenWhenPasswordMatches() {
        when(userRepository.findByUsername("viewer1")).thenReturn(Optional.of(user));
        when(user.getPasswordHash()).thenReturn("encoded-password");
        when(passwordEncoder.matches("password123", "encoded-password")).thenReturn(true);

        var response = authService.login(new LoginRequest(" VIEWER1 ", "password123"));

        verify(userRepository).findByUsername("viewer1");
        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.user().email()).isEqualTo("viewer@example.com");
    }

    @Test
    void loginRejectsUnknownUsername() {
        when(userRepository.findByUsername("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("missing", "password123")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid username or password");

        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    void loginRejectsIncorrectPassword() {
        when(userRepository.findByUsername("viewer1")).thenReturn(Optional.of(user));
        when(user.getPasswordHash()).thenReturn("encoded-password");
        when(passwordEncoder.matches("wrong-password", "encoded-password")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("viewer1", "wrong-password")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid username or password");
    }
}
