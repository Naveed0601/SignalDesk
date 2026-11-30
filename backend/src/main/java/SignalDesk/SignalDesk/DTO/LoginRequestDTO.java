package SignalDesk.SignalDesk.DTO;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequestDTO(String username, @NotBlank(message = "Email is required")
@Email(message = "Invalid email format")
String email, @NotBlank(message = "Password is required")
                              @Size(message = "Password is incorrect")
                              String password) {
}
