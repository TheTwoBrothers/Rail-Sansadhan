package bdj.hkb.sansadhan.connection.model;

import bdj.hkb.sansadhan.connection.model.enums.ConnectionRiskLevel;
import bdj.hkb.sansadhan.railway.model.enums.DataConfidence;
import lombok.Builder;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Builder
public record ConnectionAssessment(
        UUID monitoringGroupId,
        Instant expectedArrival,
        Instant expectedDeparture,
        Duration requiredTransferTime,
        ConnectionRiskLevel riskLevel,
        Double missProbability,
        Instant assessedAt,
        Integer predictedSlackMinutes,
        DataConfidence predictionConfidence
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

}
