package bdj.hkb.sansadhan.notification.repository;

import bdj.hkb.sansadhan.notification.model.Alert;
import bdj.hkb.sansadhan.notification.model.enums.AlertStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AlertRepository extends JpaRepository<Alert, UUID> {

    List<Alert> findByMonitoringGroupIdOrderByCreatedAtDesc(
            UUID monitoringGroupId
    );

    Optional<Alert>
    findFirstByMonitoringGroupIdAndStatusOrderByCreatedAtDesc(
            UUID monitoringGroupId,
            AlertStatus status
    );
}
