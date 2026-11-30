package SignalDesk.SignalDesk.Controller;

import SignalDesk.SignalDesk.DTO.UserRegisterDTO;
import SignalDesk.SignalDesk.DTO.UserResponseDTO;
import SignalDesk.SignalDesk.Service.TokenBlackListService;
import SignalDesk.SignalDesk.Service.UserService;
import SignalDesk.SignalDesk.Util.JwtService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userServices;

    public UserController(UserService userService){
        this.userServices = userService;
    }

    @PostMapping
    public ResponseEntity<UserResponseDTO> addUser(@Valid @RequestBody UserRegisterDTO userRegisterDTO){
        UserResponseDTO response = userServices.registerNewUser(userRegisterDTO);
        return ResponseEntity.ok(response);
    }
}
