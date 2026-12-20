package bdj.hkb.sansadhan.journey.model;

import bdj.hkb.sansadhan.journey.model.enums.JourneyStatus;
import bdj.hkb.sansadhan.railway.model.TrainRunId;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "journeys")
public class Journey {
    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID sessionId;

    private UUID monitoringGroupId;

    @ElementCollection
    @CollectionTable(
            name = "journey_legs",
            joinColumns = @JoinColumn(name = "journey_id")
    )
    @OrderColumn(name = "leg_order")
    private List<JourneyLeg> legs = new ArrayList<>();

    @ElementCollection
    @CollectionTable(
            name = "journey_connections",
            joinColumns = @JoinColumn(name = "journey_id")
    )
    @OrderColumn(name = "connection_order")
    private List<Connection> connections = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JourneyStatus status;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    private static final Duration MONITORING_GRACE_PERIOD =
            Duration.ofHours(24);

    public Journey(
            UUID sessionId,
            List<JourneyLeg> legs,
            List<Connection> connections,
            Instant now
    ) {
        Objects.requireNonNull(sessionId);
        Objects.requireNonNull(legs);
        Objects.requireNonNull(connections);
        Objects.requireNonNull(now);

        if (legs.size() != 2 || connections.size() != 1) {
            throw new IllegalArgumentException(
                    "V1 requires two legs and one connection"
            );
        }

        if (!connections.getFirst().arrivingLegId()
                .equals(legs.getFirst().id())
                || !connections.getFirst().departingLegId()
                .equals(legs.getLast().id())) {
            throw new IllegalArgumentException(
                    "Connection does not match journey legs"
            );
        }

        this.id = UUID.randomUUID();
        this.sessionId = sessionId;
        this.legs = new ArrayList<>(List.copyOf(legs));
        this.connections = new ArrayList<>(
                List.copyOf(connections)
        );
        this.status = JourneyStatus.CREATED;
        this.createdAt = now;
        this.updatedAt = now;
    }



    public boolean isMonitoringExpired(Instant now) {

        Instant scheduledDeparture = connections.getFirst()
                .scheduledDeparture();

        Instant expirationTime = scheduledDeparture
                .plus(MONITORING_GRACE_PERIOD);

        return !now.isBefore(expirationTime);
    }

    public void startMonitoring(UUID groupId, Instant now) {
        if (status != JourneyStatus.CREATED) {
            throw new IllegalStateException(
                    "Journey cannot start monitoring"
            );
        }

        if (isMonitoringExpired(now)) {
            throw new IllegalStateException(
                    "Connection monitoring deadline has passed"
            );
        }

        this.monitoringGroupId = Objects.requireNonNull(groupId);
        this.status = JourneyStatus.MONITORING;
        this.updatedAt = Objects.requireNonNull(now);
    }

    public void cancel(Instant now) {
        if (status == JourneyStatus.CANCELLED) {
            return;
        }

        if (status != JourneyStatus.CREATED && !isActive()) {
            throw new IllegalStateException(
                    "Journey cannot be cancelled"
            );
        }

        this.status = JourneyStatus.CANCELLED;
        this.updatedAt = now;
    }

    public void complete(Instant now) {
        if (!isActive()) {
            throw new IllegalStateException(
                    "Journey cannot be completed"
            );
        }

        this.status = JourneyStatus.COMPLETED;
        this.updatedAt = now;
    }

    public void expire(Instant now) {
        if (status != JourneyStatus.CREATED && !isActive()) {
            throw new IllegalStateException(
                    "Journey cannot be expired"
            );
        }

        this.status = JourneyStatus.EXPIRED;
        this.updatedAt = now;
    }

    public boolean isActive() {
        return status == JourneyStatus.MONITORING;
    }

    public Set<TrainRunId> getTrainRunIds() {
        return legs.stream()
                .map(JourneyLeg::runId)
                .collect(Collectors.toUnmodifiableSet());
    }

    public List<JourneyLeg> getLegs() {
        return List.copyOf(legs);
    }

    public List<Connection> getConnections() {
        return List.copyOf(connections);
    }
}
