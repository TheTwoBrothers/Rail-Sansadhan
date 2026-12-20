package bdj.hkb.sansadhan.journey.model;

import bdj.hkb.sansadhan.railway.model.TrainRunId;
import jakarta.persistence.Embeddable;
import lombok.Builder;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Builder
@Embeddable
public record JourneyLeg (
        UUID id,
        int sequence,
        TrainRunId runId,
        String boardingStationCode,
        String destinationStationCode,
        Instant scheduledBoardingTime,
        Instant scheduledArrivalTime
){

    public JourneyLeg {
        Objects.requireNonNull(id);
        Objects.requireNonNull(runId);
        Objects.requireNonNull(boardingStationCode);
        Objects.requireNonNull(destinationStationCode);
        Objects.requireNonNull(scheduledBoardingTime);
        Objects.requireNonNull(scheduledArrivalTime);

        if (sequence < 1) {
            throw new IllegalArgumentException(
                    "Invalid leg sequence"
            );
        }

        if (!scheduledArrivalTime.isAfter(scheduledBoardingTime)) {
            throw new IllegalArgumentException(
                    "Arrival must be after boarding"
            );
        }
    }

    public Duration getScheduledDuration() {
        return Duration.between(
                scheduledBoardingTime,
                scheduledArrivalTime
        );
    }

}
