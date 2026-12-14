package ro.kutaba.finance.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import ro.kutaba.finance.config.JwtService;
import ro.kutaba.finance.exception.InvalidCredentialsException;
import ro.kutaba.finance.exception.UsernameAlreadyExistsException;
import ro.kutaba.finance.refresh.RefreshToken;
import ro.kutaba.finance.refresh.RefreshTokenService;
import ro.kutaba.finance.user.Role;
import ro.kutaba.finance.user.User;
import ro.kutaba.finance.user.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String DUMMY_HASH = "$2a$10$dummy";

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private RefreshTokenService refreshTokenService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        // The constructor hashes a dummy password once, used for unknown usernames
        when(passwordEncoder.encode(anyString())).thenReturn(DUMMY_HASH);
        authService = new AuthService(userRepository, passwordEncoder, jwtService, refreshTokenService);
    }

    @Test
    void loginReturnsTokensForValidCredentials() {
        User user = new User("victor", "stored-hash", Role.USER);
        when(userRepository.findByUsername("victor")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret123", "stored-hash")).thenReturn(true);
        when(jwtService.generateAccessToken("victor")).thenReturn("access-token");
        when(refreshTokenService.createRefreshToken(user))
                .thenReturn(new RefreshToken("refresh-token", LocalDateTime.now().plusDays(7), user));

        AuthResponse response = authService.login(new LoginRequest("victor", "secret123"));

        assertEquals("access-token", response.accessToken());
        assertEquals("refresh-token", response.refreshToken());
    }

    @Test
    void loginWithWrongPasswordFailsWithInvalidCredentials() {
        User user = new User("victor", "stored-hash", Role.USER);
        when(userRepository.findByUsername("victor")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "stored-hash")).thenReturn(false);

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(new LoginRequest("victor", "wrong-password")));
    }

    @Test
    void loginWithUnknownUsernameFailsTheSameWayAndStillChecksAPassword() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(new LoginRequest("ghost", "secret123")));

        // The dummy hash is checked, so the response time does not reveal that the user is missing
        verify(passwordEncoder).matches("secret123", DUMMY_HASH);
        verify(refreshTokenService, never()).createRefreshToken(any());
    }

    @Test
    void registerRejectsAnExistingUsername() {
        when(userRepository.findByUsername("victor"))
                .thenReturn(Optional.of(new User("victor", "stored-hash", Role.USER)));

        assertThrows(UsernameAlreadyExistsException.class,
                () -> authService.register(new RegisterRequest("victor", "secret123")));

        verify(userRepository, never()).save(any());
    }

    @Test
    void registerStoresTheHashedPasswordNotThePlainOne() {
        when(userRepository.findByUsername("victor")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("secret123")).thenReturn("hashed-secret");

        authService.register(new RegisterRequest("victor", "secret123"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertEquals("hashed-secret", saved.getValue().getPassword());
        assertEquals(Role.USER, saved.getValue().getRole());
    }
}
