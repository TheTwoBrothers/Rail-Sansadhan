package bdj.hkb.sansadhan.notification.model;

import bdj.hkb.sansadhan.connection.model.enums.ConnectionRiskLevel;
import bdj.hkb.sansadhan.notification.model.enums.AlertStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(
        name = "alerts",
        indexes = @Index(
                name = "idx_alert_group_created",
                columnList = "monitoring_group_id, created_at"
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Alert {

    @Id
    private UUID id;

    @Column(name = "monitoring_group_id", nullable = false)
    private UUID monitoringGroupId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ConnectionRiskLevel riskLevel;

    @Column(nullable = false, columnDefinition = "text")
    private String message;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    private Instant publishedAt;

    private String snsMessageId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertStatus status;

    public Alert(
            UUID monitoringGroupId,
            ConnectionRiskLevel riskLevel,
            String message,
            Instant createdAt
    ) {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Alert message cannot be empty"
            );
        }

        this.id = UUID.randomUUID();
        this.monitoringGroupId =
                Objects.requireNonNull(monitoringGroupId);

        this.riskLevel = Objects.requireNonNull(riskLevel);
        this.message = message;
        this.createdAt = Objects.requireNonNull(createdAt);
        this.status = AlertStatus.PENDING;
    }

    public void markPublished(
            String snsMessageId,
            Instant publishedAt
    ) {
        if (status != AlertStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending alerts can be published"
            );
        }

        this.snsMessageId = Objects.requireNonNull(snsMessageId);
        this.publishedAt = Objects.requireNonNull(publishedAt);
        this.status = AlertStatus.PUBLISHED;
    }

    public void markFailed() {
        if (status != AlertStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending alerts can be marked as failed"
            );
        }

        this.status = AlertStatus.FAILED;
    }
}
