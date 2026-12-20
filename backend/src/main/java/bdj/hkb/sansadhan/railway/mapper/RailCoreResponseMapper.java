package bdj.hkb.sansadhan.railway.mapper;

import bdj.hkb.sansadhan.railway.dto.railcore.*;
import bdj.hkb.sansadhan.railway.model.*;
import bdj.hkb.sansadhan.railway.model.enums.DataConfidence;
import bdj.hkb.sansadhan.railway.model.enums.StopType;
import bdj.hkb.sansadhan.railway.model.enums.TimingBasis;
import bdj.hkb.sansadhan.railway.model.enums.TrainRunningStatus;
import org.springframework.stereotype.Component;

import java.time.*;
import java.util.List;
import java.util.Locale;

@Component
public class RailCoreResponseMapper {
    public TrainRunSnapshot toSnapshot(
            RailCoreLiveResponse response,
            Instant fetchedAt
    ) {
        RailCoreTrainDTO dto = response.data();

        TrainRunId runId = new TrainRunId(
                dto.trainNumber(),
                dto.startDate()
        );

        if (dto.stations() == null || dto.stations().isEmpty()) {
            throw new IllegalArgumentException(
                    "RailCore response contains no station information"
            );
        }

        List<TrainStop> stops = dto.stations()
                .stream()
                .map(this::toTrainStop)
                .toList();

        return TrainRunSnapshot.builder()
                .runId(runId)
                .trainName(dto.trainName())
                .trainType(dto.trainType())
                .sourceStationCode(dto.sourceStationCode())
                .destinationStationCode(dto.destinationStationCode())
                .currentStationCode(dto.currentStationCode())
                .nextStationCode(dto.nextStationCode())
                .status(mapRunningStatus(dto.status()))
                .fullyCancelled(isFullyCancelled(dto.cancellation()))
                .currentDelayMinutes(dto.delayMinutes())
                .confidence(mapConfidence(dto.confidence()))
                .distanceCoveredKm(dto.distanceCoveredKm())
                .totalDistanceKm(dto.totalDistanceKm())
                .freshness(toFreshness(dto, fetchedAt))
                .stops(stops)
                .build();
    }

    private TrainStop toTrainStop(RailCoreStopDTO dto) {

        if (dto.sequence() == null) {
            throw new IllegalArgumentException(
                    "Station sequence is missing"
            );
        }

        return TrainStop.builder()
                .stationCode(dto.stationCode())
                .stationName(dto.stationName())
                .sequence(dto.sequence())
                .scheduledArrival(toInstant(dto.scheduledArrival()))
                .scheduledDeparture(toInstant(dto.scheduledDeparture()))
                .estimatedArrival(toInstant(dto.eta()))
                .estimatedDeparture(toInstant(dto.etd()))
                .actualArrival(toInstant(dto.actualArrival()))
                .actualDeparture(toInstant(dto.actualDeparture()))
                .lastReportedAt(toInstant(dto.lastReportedAt()))
                .arrivalDelayMinutes(dto.arrivalDelayMinutes())
                .departureDelayMinutes(dto.departureDelayMinutes())
                .platformNumber(dto.platformNumber())
                .haltMinutes(dto.haltMinutes())
                .distanceKm(dto.distanceKm())
                .stopping(Boolean.TRUE.equals(dto.stopping()))
                .hasArrived(Boolean.TRUE.equals(dto.hasArrived()))
                .hasDeparted(Boolean.TRUE.equals(dto.hasDeparted()))
                .diverted(Boolean.TRUE.equals(dto.diverted()))
                .stopType(mapStopType(dto.stopType()))
                .timingBasis(mapTimingBasis(dto.timingBasis()))
                .build();
    }

    public List<TrainRouteOption> toRouteOptions(
            RailCoreRouteResponse response
    ) {
        if (response == null
                || !response.success()
                || response.data() == null) {

            throw new IllegalStateException(
                    "Invalid RailCore route response"
            );
        }

        if (response.data().trains() == null) {
            return List.of();
        }

        LocalDate date = response.data().journeyDate();
        ZoneId zone = ZoneId.of("Asia/Kolkata");

        return response.data().trains().stream()
                .map(train -> {

                    Instant departure = date
                            .atTime(train.departureTime())
                            .atZone(zone)
                            .toInstant();

                    Instant arrival = departure.plus(
                            Duration.ofMinutes(
                                    train.durationMinutes()
                            )
                    );

                    List<TrainRouteOption.ClassAvailability>
                            availability =
                            train.availabilitySummary() == null
                                    ? List.of()
                                    : train.availabilitySummary()
                                    .stream()
                                    .map(item ->
                                            new TrainRouteOption
                                                    .ClassAvailability(
                                                    item.classCode(),
                                                    item.status(),
                                                    item.fare()
                                            ))
                                    .toList();

                    return TrainRouteOption.builder()
                            .trainNumber(train.trainNumber())
                            .trainName(train.trainName())
                            .trainType(train.trainType())
                            .fromStationCode(train.fromStationCode())
                            .toStationCode(train.toStationCode())
                            .scheduledDeparture(departure)
                            .scheduledArrival(arrival)
                            .durationMinutes(train.durationMinutes())
                            .classes(train.classes() == null
                                    ? List.of()
                                    : List.copyOf(train.classes()))
                            .availability(availability)
                            .build();
                })
                .toList();
    }

    private DataFreshness toFreshness(
            RailCoreTrainDTO dto,
            Instant fetchedAt
    ) {
        RailCoreFreshnessDTO freshness = dto.freshness();

        OffsetDateTime lastReportedAt = dto.lastReportedAt();
        OffsetDateTime retrievedAt = null;

        if (freshness != null) {
            retrievedAt = freshness.retrievedAt();

            if (freshness.lastReportedAt() != null) {
                lastReportedAt = freshness.lastReportedAt();
            }
        }

        return new DataFreshness(
                toInstant(lastReportedAt),
                toInstant(retrievedAt),
                fetchedAt
        );
    }

    private Instant toInstant(OffsetDateTime timestamp) {
        return timestamp == null
                ? null
                : timestamp.toInstant();
    }

    private boolean isFullyCancelled(
            RailCoreCancellationDTO cancellation
    ) {
        return cancellation != null
                && Boolean.TRUE.equals(cancellation.fullyCancelled());
    }

    private TrainRunningStatus mapRunningStatus(String status) {
        if (status != null
                && status.equalsIgnoreCase("AT_STATION")) {
            return TrainRunningStatus.RUNNING;
        }

        return parseEnum(
                TrainRunningStatus.class,
                status,
                TrainRunningStatus.UNKNOWN
        );
    }

    private DataConfidence mapConfidence(String confidence) {
        return parseEnum(
                DataConfidence.class,
                confidence,
                DataConfidence.UNKNOWN
        );
    }

    private StopType mapStopType(String stopType) {
        return parseEnum(
                StopType.class,
                stopType,
                StopType.UNKNOWN
        );
    }

    private TimingBasis mapTimingBasis(String timingBasis) {
        return parseEnum(
                TimingBasis.class,
                timingBasis,
                TimingBasis.UNKNOWN
        );
    }

    private <E extends Enum<E>> E parseEnum(
            Class<E> enumType,
            String value,
            E fallback
    ) {
        if (value == null || value.isBlank()) {
            return fallback;
        }

        try {
            return Enum.valueOf(
                    enumType,
                    value.trim().toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
