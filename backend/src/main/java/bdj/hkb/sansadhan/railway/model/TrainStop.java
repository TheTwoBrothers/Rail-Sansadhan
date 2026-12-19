package bdj.hkb.sansadhan.railway.model;

import bdj.hkb.sansadhan.railway.model.enums.StopType;
import bdj.hkb.sansadhan.railway.model.enums.TimingBasis;
import lombok.Builder;

import java.time.Instant;
import java.util.Optional;

@Builder
public record TrainStop(
        String stationCode,
        String stationName,
        int sequence,
        Instant scheduledArrival,
        Instant scheduledDeparture,
        Instant estimatedArrival,
        Instant estimatedDeparture,
        Instant actualArrival,
        Instant actualDeparture,
        Instant lastReportedAt,
        Integer arrivalDelayMinutes,
        Integer departureDelayMinutes,
        String platformNumber,
        Integer haltMinutes,
        Double distanceKm,
        boolean stopping,
        boolean hasArrived,
        boolean hasDeparted,
        boolean diverted,
        StopType stopType,
        TimingBasis timingBasis
) {
    public TrainStop {
        if (stationCode == null || stationCode.isBlank()) {
            throw new IllegalArgumentException(
                    "Station code cannot be empty"
            );
        }

        stationCode = stationCode.trim();
    }

    public boolean isValidPassengerStop() {
        return !diverted && stopType != StopType.PASSING && (stopping || stopType == StopType.ORIGIN || stopType == StopType.DESTINATION);
    }

    public Optional<Instant> getEffectiveArrival() {
        if (actualArrival != null) {
            return Optional.of(actualArrival);
        }

        if (estimatedArrival != null) {
            return Optional.of(estimatedArrival);
        }

        return Optional.ofNullable(scheduledArrival);
    }

    public Optional<Instant> getEffectiveDeparture() {
        if (actualDeparture != null) {
            return Optional.of(actualDeparture);
        }

        if (estimatedDeparture != null) {
            return Optional.of(estimatedDeparture);
        }
        return Optional.ofNullable(scheduledDeparture);
    }
}
