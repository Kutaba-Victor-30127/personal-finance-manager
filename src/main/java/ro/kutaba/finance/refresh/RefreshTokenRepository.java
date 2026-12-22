package ro.kutaba.finance.refresh;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import ro.kutaba.finance.user.User;

import jakarta.persistence.LockModeType;

import java.time.LocalDateTime;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long>{

    Optional<RefreshToken> findByToken(String token);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select refreshToken from RefreshToken refreshToken where refreshToken.token = :token")
    Optional<RefreshToken> findByTokenForUpdate(@Param("token") String token);

    Optional<RefreshToken> findByUser(User user);

    /**
     * Stores the user's refresh token in one atomic statement: inserts it, or replaces
     * the existing one (there is at most one per user, user_id is UNIQUE).
     * Concurrent logins of the same user cannot conflict: PostgreSQL serializes them on the row.
     */
    @Modifying
    @Query(value = """
            INSERT INTO refresh_tokens (token, expiry_date, user_id)
            VALUES (:token, :expiryDate, :userId)
            ON CONFLICT (user_id)
            DO UPDATE SET token = EXCLUDED.token, expiry_date = EXCLUDED.expiry_date
            """, nativeQuery = true)
    void upsertForUser(@Param("token") String token,
                       @Param("expiryDate") LocalDateTime expiryDate,
                       @Param("userId") Long userId);

}
