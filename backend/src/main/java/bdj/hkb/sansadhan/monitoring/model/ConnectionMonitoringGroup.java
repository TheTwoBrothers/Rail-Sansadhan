package bdj.hkb.sansadhan.monitoring.model;

import bdj.hkb.sansadhan.connection.model.ConnectionAssessment;
import bdj.hkb.sansadhan.connection.model.enums.ConnectionRiskLevel;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(
        name = "connection_monitoring_groups",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_connection_group_key",
                columnNames = {
                        "first_train_number",
                        "first_origin_date",
                        "second_train_number",
                        "second_origin_date",
                        "interchange_station_code",
                        "destination_station_code",
                        "minimum_transfer_minutes"
                }
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ConnectionMonitoringGroup {

    @Id
    private UUID id;

    @Embedded
    @AttributeOverrides({

            @AttributeOverride(
                    name = "firstTrain.trainNumber",
                    column = @Column(
                            name = "first_train_number",
                            nullable = false
                    )
            ),

            @AttributeOverride(
                    name = "firstTrain.originDate",
                    column = @Column(
                            name = "first_origin_date",
                            nullable = false
                    )
            ),

            @AttributeOverride(
                    name = "secondTrain.trainNumber",
                    column = @Column(
                            name = "second_train_number",
                            nullable = false
                    )
            ),

            @AttributeOverride(
                    name = "secondTrain.originDate",
                    column = @Column(
                            name = "second_origin_date",
                            nullable = false
                    )
            ),

            @AttributeOverride(
                    name = "interchangeStationCode",
                    column = @Column(
                            name = "interchange_station_code",
                            nullable = false
                    )
            ),

            @AttributeOverride(
                    name = "destinationStationCode",
                    column = @Column(
                            name = "destination_station_code",
                            nullable = false
                    )
            ),

            @AttributeOverride(
                    name = "minimumTransferMinutes",
                    column = @Column(
                            name = "minimum_transfer_minutes",
                            nullable = false
                    )
            )
    })
    private ConnectionKey connectionKey;

    @Column(name = "sns_topic_arn")
    private String snsTopicArn;

    @Column(name = "last_notified_at")
    private Instant lastNotifiedAt;

    @Column(name = "next_notification_at")
    private Instant nextNotificationAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Embedded
    private ConnectionAssessment latestAssessment;

    @Enumerated(EnumType.STRING)
    private ConnectionRiskLevel lastPublishedRiskLevel;

    public void recordAssessment(
            ConnectionAssessment assessment
    ) {
        Objects.requireNonNull(assessment);

        if (!id.equals(assessment.monitoringGroupId())) {
            throw new IllegalArgumentException(
                    "Assessment belongs to a different monitoring group"
            );
        }

        this.latestAssessment = assessment;
        this.updatedAt = assessment.assessedAt();
    }

    public void recordNotificationPublished(
            ConnectionAssessment assessment,
            Instant publishedAt,
            Duration interval
    ) {
        Objects.requireNonNull(assessment);
        Objects.requireNonNull(publishedAt);
        Objects.requireNonNull(interval);

        if (!id.equals(assessment.monitoringGroupId())) {
            throw new IllegalArgumentException(
                    "Assessment belongs to a different monitoring group"
            );
        }

        if (interval.isNegative() || interval.isZero()) {
            throw new IllegalArgumentException(
                    "Notification interval must be positive"
            );
        }

        this.lastPublishedRiskLevel = assessment.riskLevel();
        this.lastNotifiedAt = publishedAt;
        this.nextNotificationAt = publishedAt.plus(interval);
        this.updatedAt = publishedAt;
    }

    public void assignSnsTopicArn(String topicArn) {

        if (topicArn == null || topicArn.isBlank()) {
            throw new IllegalArgumentException(
                    "SNS topic ARN cannot be empty"
            );
        }

        if (snsTopicArn != null && !snsTopicArn.equals(topicArn)) {
            throw new IllegalStateException(
                    "Monitoring group already has an SNS topic"
            );
        }

        this.snsTopicArn = topicArn;
    }

    public void clearSnsTopicArn(Instant now) {

        Objects.requireNonNull(now);

        this.snsTopicArn = null;
        this.lastNotifiedAt = null;
        this.nextNotificationAt = null;
        this.lastPublishedRiskLevel = null;
        this.updatedAt = now;
    }
}
