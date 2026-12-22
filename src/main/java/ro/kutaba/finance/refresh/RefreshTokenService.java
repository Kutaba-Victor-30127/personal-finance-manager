package ro.kutaba.finance.refresh;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ro.kutaba.finance.config.JwtService;
import ro.kutaba.finance.exception.RefreshTokenExpiredException;
import ro.kutaba.finance.exception.RefreshTokenNotFoundException;
import ro.kutaba.finance.user.User;

import java.time.LocalDateTime;

@Service
public class RefreshTokenService {
    
    private final RefreshTokenRepository refreshTokenRepository;

    private final JwtService jwtService;

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository, JwtService jwtService){
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtService = jwtService;
    }

    /**
     * Gives the user a new refresh token, replacing the previous one.
     *
     * This used to be "delete the old row, then insert a new one". When several logins of the
     * same user arrived at once (e.g. a double-clicked login button), they all read the same old
     * row, the first one deleted it, and the others failed with StaleObjectStateException (500).
     * A single INSERT ... ON CONFLICT DO UPDATE is atomic, so concurrent logins all succeed
     * and the last one wins.
     */
    @Transactional
    public RefreshToken createRefreshToken(User user){

        String token = jwtService.generateRefreshToken(user.getUsername());
        LocalDateTime expiryDate = LocalDateTime.now().plusDays(7);

        refreshTokenRepository.upsertForUser(token, expiryDate, user.getId());

        // The values just written to the database; callers only need the token string
        return new RefreshToken(token, expiryDate, user);
    }

    public RefreshToken findByToken(String token){

        return refreshTokenRepository.findByToken(token)
                            .orElseThrow(RefreshTokenNotFoundException::new);
    }

    public RefreshToken findByTokenForUpdate(String token) {

        return refreshTokenRepository.findByTokenForUpdate(token)
                            .orElseThrow(RefreshTokenNotFoundException::new);
    }

    public RefreshToken verifyExpiration(RefreshToken token){

        if (token.getExpiryDate().isBefore(LocalDateTime.now())){
            refreshTokenRepository.delete(token);

            throw new RefreshTokenExpiredException();
        }
        return token;
    }

    public void delete(RefreshToken refreshToken){

        refreshTokenRepository.delete(refreshToken);
        refreshTokenRepository.flush();
    }


}
