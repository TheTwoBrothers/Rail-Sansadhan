package bdj.hkb.sansadhan.journey.repository;

import bdj.hkb.sansadhan.journey.model.Journey;
import bdj.hkb.sansadhan.journey.model.enums.JourneyStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JourneyRepository extends JpaRepository<Journey, UUID> {
    List<Journey> findBySessionId(UUID sessionId);

    Optional<Journey> findByIdAndSessionId(
            UUID id,
            UUID sessionId
    );

    List<Journey> findByStatus(JourneyStatus status);

    List<Journey> findByMonitoringGroupIdAndStatus(
            UUID monitoringGroupId,
            JourneyStatus status
    );

    @EntityGraph(attributePaths = "connections")
    List<Journey> findByMonitoringGroupId(UUID monitoringGroupId);


}
