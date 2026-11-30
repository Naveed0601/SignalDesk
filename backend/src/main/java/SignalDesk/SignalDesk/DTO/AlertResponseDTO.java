package SignalDesk.SignalDesk.DTO;


import SignalDesk.SignalDesk.enums.AlertStatus;
import SignalDesk.SignalDesk.enums.Severity;

public record AlertResponseDTO(
        Long id,
        String serviceName,
        Severity severity,
        String message,
        AlertStatus status
) {}
