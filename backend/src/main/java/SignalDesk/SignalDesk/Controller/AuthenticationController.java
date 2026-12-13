package SignalDesk.SignalDesk.Controller;

import SignalDesk.SignalDesk.DTO.LoginRequestDTO;
import SignalDesk.SignalDesk.DTO.LoginResponseDTO;
import SignalDesk.SignalDesk.Service.AuthenticationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthenticationController {

    private final AuthenticationService authenticationService;

    public AuthenticationController(AuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO loginRequestDTO) {
        return ResponseEntity.ok(authenticationService.login(loginRequestDTO));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if(authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.badRequest().build();
        }

        String token = authHeader.substring(7).trim();;

        if(token.isEmpty()){
            return ResponseEntity.badRequest().build();
        }

        authenticationService.logout(token);

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}
