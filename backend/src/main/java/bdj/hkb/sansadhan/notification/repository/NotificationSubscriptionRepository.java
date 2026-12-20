package bdj.hkb.sansadhan.notification.repository;

import bdj.hkb.sansadhan.notification.model.NotificationSubscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationSubscriptionRepository extends JpaRepository<NotificationSubscription, UUID> {

    Optional<NotificationSubscription>
    findByMonitoringGroupIdAndRegistrationToken(
            UUID monitoringGroupId,
            String registrationToken
    );

    List<NotificationSubscription>
    findBySessionIdAndMonitoringGroupId(
            UUID sessionId,
            UUID monitoringGroupId
    );

    List<NotificationSubscription>
    findByMonitoringGroupId(UUID monitoringGroupId);

    List<NotificationSubscription>
    findByMonitoringGroupIdAndSnsSubscriptionArnIsNotNull(
            UUID monitoringGroupId
    );

}
