package SignalDesk.SignalDesk.DTO;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserRegisterDTO(@NotBlank(message = "Username is required")
                              @Size(min = 4, max = 20, message = "Username must be between 4 and 20 characters")
                              String username, @NotBlank(message = "Email is required")
                              @Email(message = "Invalid email format")
                              String email, @NotBlank(message = "Password is required")
                              @Size(min = 8, message = "Password must be at least 8 characters")
                              String password) {
}