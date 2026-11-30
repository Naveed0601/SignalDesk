package SignalDesk.SignalDesk.DTO;


import SignalDesk.SignalDesk.enums.Severity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AlertRequestDTO(

        @NotBlank(message = "Service name is required")
        @Size(max = 100)
        String serviceName,

        @NotNull(message = "Severity is required")
        Severity severity,

        @NotBlank(message = "Message is required")
        @Size(max = 2000)
        String message,

        @NotBlank(message = "Source is required")
        @Size(max = 100)
        String source

) {}