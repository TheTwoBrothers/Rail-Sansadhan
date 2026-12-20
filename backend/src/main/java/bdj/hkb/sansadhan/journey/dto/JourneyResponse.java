package bdj.hkb.sansadhan.journey.dto;

import bdj.hkb.sansadhan.journey.model.Connection;
import bdj.hkb.sansadhan.journey.model.Journey;
import bdj.hkb.sansadhan.journey.model.JourneyLeg;
import bdj.hkb.sansadhan.journey.model.enums.JourneyStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record JourneyResponse(
        UUID id,
        UUID monitoringGroupId,
        List<JourneyLeg> legs,
        List<Connection> connections,
        JourneyStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static JourneyResponse from(Journey journey) {
        return new JourneyResponse(
                journey.getId(),
                journey.getMonitoringGroupId(),
                journey.getLegs(),
                journey.getConnections(),
                journey.getStatus(),
                journey.getCreatedAt(),
                journey.getUpdatedAt()
        );
    }
}
