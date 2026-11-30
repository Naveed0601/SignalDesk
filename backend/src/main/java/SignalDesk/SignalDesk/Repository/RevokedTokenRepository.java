package SignalDesk.SignalDesk.Repository;

import SignalDesk.SignalDesk.Entity.RevokedToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

public interface RevokedTokenRepository extends JpaRepository<RevokedToken, String> {
    boolean existsByTokenHash(String token);
    long deleteByExpiresAtBefore(Instant now);
}
