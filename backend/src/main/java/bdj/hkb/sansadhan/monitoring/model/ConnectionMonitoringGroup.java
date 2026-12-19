package bdj.hkb.sansadhan.monitoring.model;

import bdj.hkb.sansadhan.connection.model.ConnectionAssessment;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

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
}
