package SignalDesk.SignalDesk.Entity;
import SignalDesk.SignalDesk.enums.AlertStatus;
import SignalDesk.SignalDesk.enums.Severity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "alerts")
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String serviceName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Severity severity;

    @Column(nullable = false, length = 2000)
    private String message;

    @Column(nullable = false, length = 100)
    private String source;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AlertStatus status;

    public Alert(
            String serviceName,
            Severity severity,
            String message,
            String source
    ) {
        this.serviceName = serviceName;
        this.severity = severity;
        this.message = message;
        this.source = source;
        this.status = AlertStatus.RECEIVED;
    }
}
