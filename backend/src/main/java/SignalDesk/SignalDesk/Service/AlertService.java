package SignalDesk.SignalDesk.Service;

import SignalDesk.SignalDesk.Entity.Alert;
import SignalDesk.SignalDesk.Repository.AlertRepository;
import SignalDesk.SignalDesk.enums.Severity;
import org.springframework.stereotype.Service;

@Service
public class AlertService {

    private final AlertRepository alertRepository;

    public AlertService(AlertRepository alertRepository) {
        this.alertRepository = alertRepository;
    }

    public Alert createAlert(
            String serviceName,
            Severity severity,
            String message,
            String source) {

        Alert alert = new Alert(
                serviceName,
                severity,
                message,
                source
        );

        return alertRepository.save(alert);
    }
}
