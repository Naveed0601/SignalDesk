package SignalDesk.SignalDesk.Service;

import SignalDesk.SignalDesk.DTO.LoginRequestDTO;
import SignalDesk.SignalDesk.DTO.LoginResponseDTO;
import SignalDesk.SignalDesk.Entity.Users;
import SignalDesk.SignalDesk.Repository.UserRepository;
import SignalDesk.SignalDesk.Util.JwtService;
import jakarta.transaction.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenBlackListService tokenBlackListService;

    public AuthenticationService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService, TokenBlackListService tokenBlackListService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.tokenBlackListService = tokenBlackListService;
    }

    public LoginResponseDTO login(LoginRequestDTO dto) {
        Users user = userRepository.findByEmail(dto.email())
                .orElseThrow(
                        () -> new RuntimeException("User not found")
                );

        if (!passwordEncoder.matches(
                dto.password(), user.getPassword())) {
            throw new RuntimeException("Incorrect password");
        }

        String token = jwtService.generateToken(user);

        return new LoginResponseDTO(user.getEmail(), token);
    }

    @Transactional
    public void logout(String token) {
        tokenBlackListService.revoke(token);
    }
}
