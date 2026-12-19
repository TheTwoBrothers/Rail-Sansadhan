package bdj.hkb.sansadhan.railway.model;

import bdj.hkb.sansadhan.railway.model.enums.DataConfidence;
import bdj.hkb.sansadhan.railway.model.enums.TimingBasis;
import bdj.hkb.sansadhan.railway.model.enums.TrainRunningStatus;
import lombok.Builder;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Builder
public record TrainRunSnapshot(
        TrainRunId runId,
        String trainName,
        String trainType,
        String sourceStationCode,
        String destinationStationCode,
        String currentStationCode,
        String nextStationCode,
        TrainRunningStatus status,
        boolean fullyCancelled,
        Integer currentDelayMinutes,
        DataConfidence confidence,
        Double distanceCoveredKm,
        Double totalDistanceKm,
        DataFreshness freshness,
        List<TrainStop> stops
) {
    public TrainRunSnapshot {
        Objects.requireNonNull(runId, "Train run ID cannot be null");

        Objects.requireNonNull(freshness, "Data freshness cannot be null");

        stops = stops == null ? List.of() : List.copyOf(stops);

        status = status == null
                ? TrainRunningStatus.UNKNOWN
                : status;

        confidence = confidence == null
                ? DataConfidence.UNKNOWN
                : confidence;
    }

    public Optional<TrainStop> getStop(String stationCode) {
        return stops.stream()
                .filter(stop -> stop.stationCode()
                        .equalsIgnoreCase(stationCode))
                .findFirst();
    }

    public List<TrainStop> getPassengerStops() {
        return stops.stream()
                .filter(TrainStop::isValidPassengerStop)
                .toList();
    }

    public List<TrainStop> getReportedStops() {
        return stops.stream()
                .filter(stop ->
                        stop.timingBasis() == TimingBasis.REPORTED
                                || stop.actualArrival() != null
                                || stop.actualDeparture() != null)
                .toList();
    }

    public boolean isCancelled() {
        return fullyCancelled
                || status == TrainRunningStatus.CANCELLED;
    }
}
