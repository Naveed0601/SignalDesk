package SignalDesk.SignalDesk.Service;

import SignalDesk.SignalDesk.Entity.RevokedToken;
import SignalDesk.SignalDesk.Repository.RevokedTokenRepository;
import SignalDesk.SignalDesk.Util.JwtService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;

@Service
public class TokenBlackListService {
    private final RevokedTokenRepository revokedTokenRepository;
    private final JwtService jwtService;

    public TokenBlackListService(RevokedTokenRepository revokedTokenRepository, JwtService jwtService) {
        this.revokedTokenRepository = revokedTokenRepository;
        this.jwtService = jwtService;
    }

    @Transactional
    public void revoke(String token) {
        String tokenHash = hashToken(token);

        if(revokedTokenRepository.existsByTokenHash(tokenHash)) {
            return;
        }

        Instant expiresAt = jwtService.extractExpiration(token).toInstant();

        revokedTokenRepository.save(new RevokedToken(tokenHash, expiresAt));
    }

    @Transactional(readOnly = true)
    public boolean isRevoked(String token){
        return revokedTokenRepository.existsByTokenHash(hashToken(token));
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(token.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "SHA-256 is not available", e
            );
        }
    }

}
