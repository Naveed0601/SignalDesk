package SignalDesk.SignalDesk.Service;

import SignalDesk.SignalDesk.DTO.UserRegisterDTO;
import SignalDesk.SignalDesk.DTO.UserResponseDTO;
import SignalDesk.SignalDesk.Entity.Users;
import SignalDesk.SignalDesk.Repository.UserRepository;
import SignalDesk.SignalDesk.enums.Role;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UserResponseDTO registerNewUser(UserRegisterDTO dto){
        Optional<Users> existUser = userRepository.findByEmail(dto.email());

        if(existUser.isPresent()){
            throw new RuntimeException("User with this email already exists");
        }

        Users user = new Users();

        user.setUsername(dto.username());
        user.setEmail(dto.email());
        user.setPassword(passwordEncoder.encode(dto.password()));
        user.setRole(Role.USER);

        Users newUser = userRepository.save(user);

        return new UserResponseDTO(user.getId(), user.getUsername(), user.getEmail());
    }

}
