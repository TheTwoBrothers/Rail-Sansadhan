package bdj.hkb.sansadhan.connection.model;

import bdj.hkb.sansadhan.connection.model.enums.ConnectionRiskLevel;
import bdj.hkb.sansadhan.monitoring.model.ConnectionKey;
import bdj.hkb.sansadhan.monitoring.model.ConnectionMonitoringGroup;
import bdj.hkb.sansadhan.railway.model.TrainRunId;
import bdj.hkb.sansadhan.railway.model.TrainRunSnapshot;
import bdj.hkb.sansadhan.railway.model.TrainStop;
import bdj.hkb.sansadhan.railway.model.enums.DataConfidence;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Builder;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Builder(toBuilder = true)
@Embeddable
public record ConnectionAssessment(
        UUID monitoringGroupId,
        Instant expectedArrival,
        Instant expectedDeparture,
        Duration requiredTransferTime,

        @Enumerated(EnumType.STRING)
        ConnectionRiskLevel riskLevel,

        Double missProbability,
        Integer predictedSlackMinutes,

        @Enumerated(EnumType.STRING)
        DataConfidence predictionConfidence,

        Instant assessedAt
){
    public ConnectionAssessment {
        Objects.requireNonNull(monitoringGroupId);
        Objects.requireNonNull(requiredTransferTime);
        Objects.requireNonNull(riskLevel);
        Objects.requireNonNull(assessedAt);

        if (requiredTransferTime.isNegative()) {
            throw new IllegalArgumentException(
                    "Required transfer time cannot be negative"
            );
        }

        if (missProbability != null
                && (!Double.isFinite(missProbability)
                || missProbability < 0
                || missProbability > 1)) {
            throw new IllegalArgumentException(
                    "Probability must be between 0 and 1"
            );
        }
    }

    public Optional<Duration> getAvailableTransferTime() {

        if (expectedArrival == null || expectedDeparture == null) {
            return Optional.empty();
        }

        return Optional.of(
                Duration.between(
                        expectedArrival,
                        expectedDeparture
                )
        );
    }

    public Optional<Duration> getSlack() {
        return Optional.ofNullable(predictedSlackMinutes)
                .map(Duration::ofMinutes);
    }

    public Optional<Duration> getBaselineSlack() {
        return getAvailableTransferTime()
                .map(window -> window.minus(requiredTransferTime));
    }

    private ConnectionAssessment createFinalAssessment(
            ConnectionMonitoringGroup group,
            Map<TrainRunId, TrainRunSnapshot> snapshots,
            Instant actualDeparture,
            Instant now
    ) {

        ConnectionKey key = group.getConnectionKey();

        TrainRunSnapshot first = snapshots.get(key.firstTrain());

        Instant actualArrival = first == null
                ? null
                : first.getStop(key.interchangeStationCode())
                .filter(stop -> !stop.diverted())
                .map(TrainStop::actualArrival)
                .filter(arrival -> !arrival.isAfter(now))
                .orElse(null);

        Duration requiredTransferTime = Duration.ofMinutes(
                key.minimumTransferMinutes()
        );

        ConnectionAssessment.ConnectionAssessmentBuilder builder =
                ConnectionAssessment.builder()
                        .monitoringGroupId(group.getId())
                        .expectedArrival(actualArrival)
                        .expectedDeparture(actualDeparture)
                        .requiredTransferTime(requiredTransferTime)
                        .assessedAt(now)
                        .predictionConfidence(DataConfidence.UNKNOWN);

        if (actualArrival == null) {

            return builder
                    .riskLevel(ConnectionRiskLevel.UNKNOWN)
                    .build();
        }

        Duration slack = Duration.between(
                actualArrival,
                actualDeparture
        ).minus(requiredTransferTime);

        return builder
                .predictedSlackMinutes(
                        (int) Math.floorDiv(slack.getSeconds(), 60)
                )
                .riskLevel(
                        slack.isNegative()
                                ? ConnectionRiskLevel.CRITICAL
                                : ConnectionRiskLevel.SAFE
                )
                .build();
    }

}
