package bdj.hkb.sansadhan.journey.model;

import jakarta.persistence.Embeddable;
import lombok.Builder;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Builder
@Embeddable
public record Connection(
        UUID id,
        UUID arrivingLegId,
        UUID departingLegId,
        String stationCode,
        Instant scheduledArrival,
        Instant scheduledDeparture,
        Duration minimumTransferTime
) {

    public Connection {
        Objects.requireNonNull(id);
        Objects.requireNonNull(arrivingLegId);
        Objects.requireNonNull(departingLegId);
        Objects.requireNonNull(stationCode);
        Objects.requireNonNull(scheduledArrival);
        Objects.requireNonNull(scheduledDeparture);
        Objects.requireNonNull(minimumTransferTime);

        if (arrivingLegId.equals(departingLegId)) {
            throw new IllegalArgumentException(
                    "Connection requires different journey legs"
            );
        }

        if (!scheduledDeparture.isAfter(scheduledArrival)) {
            throw new IllegalArgumentException(
                    "Departure must be after arrival"
            );
        }

        if (minimumTransferTime.isNegative()) {
            throw new IllegalArgumentException(
                    "Transfer time cannot be negative"
            );
        }
    }

    public Duration getScheduledTransferWindow() {
        return Duration.between(
                scheduledArrival,
                scheduledDeparture
        );
    }

    public Duration getScheduledSlack() {
        return getScheduledTransferWindow()
                .minus(minimumTransferTime);
    }
}
