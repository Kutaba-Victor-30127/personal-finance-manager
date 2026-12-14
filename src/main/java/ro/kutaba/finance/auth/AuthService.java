package ro.kutaba.finance.auth;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import ro.kutaba.finance.user.UserRepository;
import ro.kutaba.finance.user.Role;
import ro.kutaba.finance.user.User;
import ro.kutaba.finance.config.JwtService;
import ro.kutaba.finance.exception.UsernameAlreadyExistsException;
import ro.kutaba.finance.refresh.RefreshToken;
import ro.kutaba.finance.refresh.RefreshTokenService;
import ro.kutaba.finance.exception.InvalidCredentialsException;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    // BCrypt hash checked when the username does not exist, so a failed login
    // takes the same time whether or not the user exists (no user enumeration by timing)
    private final String dummyPasswordHash;

    public AuthService(
                    UserRepository userRepository, 
                    PasswordEncoder passwordEncoder, 
                    JwtService jwtService,
                    RefreshTokenService refreshTokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.dummyPasswordHash = passwordEncoder.encode("dummy-password-for-constant-time-login");
    }

    public void register(RegisterRequest request){

        if (userRepository.findByUsername(request.username()).isPresent()){
            throw new UsernameAlreadyExistsException();
        }

        User user = new User(
            request.username(),
            passwordEncoder.encode(request.password()),
            Role.USER
        );

        userRepository.save(user);
    }

    public AuthResponse login(LoginRequest request){
        
        User user = userRepository.findByUsername(request.username())
            .orElse(null);

        // Always run the password check, even for an unknown username, then fail the same way:
        // same status, same message and similar response time for "no such user" and "wrong password"
        String passwordHash = user != null ? user.getPassword() : dummyPasswordHash;
        boolean passwordMatches = passwordEncoder.matches(request.password(), passwordHash);

        if (user == null || !passwordMatches){
            throw new InvalidCredentialsException();
        }

        String accessToken = jwtService.generateAccessToken(user.getUsername());

        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user);

        return new AuthResponse(
            accessToken,
            refreshToken.getToken()
        );
    }

    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest request){

        RefreshToken refreshToken =
                refreshTokenService.findByTokenForUpdate(request.refreshToken());

        refreshTokenService.verifyExpiration(refreshToken);

        User user = refreshToken.getUser();

        refreshTokenService.delete(refreshToken);
        
        RefreshToken newRefreshToken = refreshTokenService.createRefreshToken(user);

        String accessToken = jwtService.generateAccessToken(user.getUsername());

        return new AuthResponse(
            accessToken,
            newRefreshToken.getToken()
        );
        
    }

    public void logout(RefreshTokenRequest request){

        RefreshToken refreshToken = 
                refreshTokenService.findByToken(
                    request.refreshToken()
                );

        refreshTokenService.delete(refreshToken);
    }

}
