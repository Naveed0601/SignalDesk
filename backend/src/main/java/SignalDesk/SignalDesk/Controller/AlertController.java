package SignalDesk.SignalDesk.Controller;


import SignalDesk.SignalDesk.DTO.AlertRequestDTO;
import SignalDesk.SignalDesk.DTO.AlertResponseDTO;
import SignalDesk.SignalDesk.Entity.Alert;
import SignalDesk.SignalDesk.Service.AlertService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/alerts")
public class AlertController {

    @Autowired
    private AlertService alertService;

    @PostMapping
    public ResponseEntity<AlertResponseDTO> createAlert(
             @Valid @RequestBody AlertRequestDTO request) {

        Alert alert = alertService.createAlert(
                request.serviceName(),
                request.severity(),
                request.message(),
                request.source()
        );

        AlertResponseDTO response = new AlertResponseDTO(
                alert.getId(),
                alert.getServiceName(),
                alert.getSeverity(),
                alert.getMessage(),
                alert.getStatus()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}

