package bdj.hkb.sansadhan.notification.model;

import jakarta.persistence.*;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(
        name = "notification_subscriptions",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_group_registration_token",
                columnNames = {
                        "monitoring_group_id",
                        "registration_token"
                }
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NotificationSubscription {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID sessionId;

    @Column(name = "monitoring_group_id", nullable = false)
    private UUID monitoringGroupId;

    @Column(
            name = "registration_token",
            nullable = false,
            length = 1024
    )
    private String registrationToken;

    private String snsEndpointArn;

    private String snsSubscriptionArn;

    @Column(nullable = false)
    private Instant createdAt;

    public NotificationSubscription(
            UUID sessionId,
            UUID monitoringGroupId,
            String registrationToken,
            Instant createdAt
    ) {
        if (registrationToken == null
                || registrationToken.isBlank()
                || registrationToken.length() > 1024) {
            throw new IllegalArgumentException(
                    "Invalid registration token"
            );
        }

        this.id = UUID.randomUUID();
        this.sessionId = Objects.requireNonNull(sessionId);
        this.monitoringGroupId =
                Objects.requireNonNull(monitoringGroupId);

        this.registrationToken = registrationToken;
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    public void markSubscribed(
            String snsEndpointArn,
            String snsSubscriptionArn
    ) {
        if (snsEndpointArn == null || snsEndpointArn.isBlank()
                || snsSubscriptionArn == null
                || snsSubscriptionArn.isBlank()) {
            throw new IllegalArgumentException(
                    "Invalid SNS subscription details"
            );
        }

        this.snsEndpointArn = snsEndpointArn;
        this.snsSubscriptionArn = snsSubscriptionArn;
    }

    public boolean isSubscribed() {
        return snsEndpointArn != null
                && snsSubscriptionArn != null;
    }
}