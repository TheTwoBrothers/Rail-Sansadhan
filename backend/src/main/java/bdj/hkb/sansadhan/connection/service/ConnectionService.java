package bdj.hkb.sansadhan.connection.service;

import bdj.hkb.sansadhan.connection.client.PredictionClient;
import bdj.hkb.sansadhan.connection.dto.PredictionRequest;
import bdj.hkb.sansadhan.connection.dto.PredictionResponse;
import bdj.hkb.sansadhan.connection.model.ConnectionAssessment;
import bdj.hkb.sansadhan.connection.model.enums.ConnectionRiskLevel;
import bdj.hkb.sansadhan.monitoring.model.ConnectionKey;
import bdj.hkb.sansadhan.monitoring.model.ConnectionMonitoringGroup;
import bdj.hkb.sansadhan.railway.model.TrainRunSnapshot;
import bdj.hkb.sansadhan.railway.model.TrainStop;
import bdj.hkb.sansadhan.railway.model.enums.DataConfidence;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.time.Clock;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConnectionService {

    private final PredictionClient predictionClient;
    private final Clock clock;

    public ConnectionAssessment assess(
            ConnectionMonitoringGroup group,
            TrainRunSnapshot first,
            TrainRunSnapshot second
    ) {
        ConnectionKey key = group.getConnectionKey();

        if (!key.firstTrain().equals(first.runId())
                || !key.secondTrain().equals(second.runId())) {
            throw new IllegalArgumentException(
                    "Train snapshots do not match monitoring group"
            );
        }

        TrainStop firstStop = findInterchange(
                first,
                key.interchangeStationCode()
        );

        TrainStop secondStop = findInterchange(
                second,
                key.interchangeStationCode()
        );

        Instant predictionTime = clock.instant();

        PredictionRequest request = buildPredictionRequest(
                key,
                first,
                second,
                firstStop,
                secondStop,
                predictionTime
        );

        PredictionResponse response = null;

        try {
            response = predictionClient.predict(request);
        } catch (RestClientException e) {
            log.warn(
                    "Prediction failed for group {}: {}",
                    group.getId(),
                    e.getClass().getSimpleName()
            );
        }

        return buildAssessment(
                group,
                firstStop,
                secondStop,
                response
        );
    }

    private PredictionRequest buildPredictionRequest(
            ConnectionKey key,
            TrainRunSnapshot first,
            TrainRunSnapshot second,
            TrainStop firstStop,
            TrainStop secondStop,
            Instant predictionTime
    ) {
        var firstFeatures =
                PredictionRequest.FirstTrainFeatures.builder()
                        .trainNumber(first.runId().trainNumber())
                        .trainType(first.trainType())
                        .currentStationCode(first.currentStationCode())
                        .currentDelayMinutes(first.currentDelayMinutes())
                        .remainingDistanceKm(
                                calculateRemainingDistance(first, firstStop))
                        .remainingStops(
                                calculateRemainingStops(first, firstStop))
                        .scheduledArrival(firstStop.scheduledArrival())
                        .estimatedArrival(
                                resolveArrival(firstStop))
                        .dataAgeSeconds(
                                calculateDataAge(first, predictionTime))
                        .confidence(first.confidence().name())
                        .recentStopDelays(
                                getRecentStopDelays(first, predictionTime))
                        .build();

        var secondFeatures =
                PredictionRequest.SecondTrainFeatures.builder()
                        .trainNumber(second.runId().trainNumber())
                        .trainType(second.trainType())
                        .currentDelayMinutes(second.currentDelayMinutes())
                        .remainingDistanceKm(
                                calculateRemainingDistance(second, secondStop))
                        .remainingStops(
                                calculateRemainingStops(second, secondStop))
                        .scheduledDeparture(secondStop.scheduledDeparture())
                        .estimatedDeparture(
                                resolveDeparture(secondStop))
                        .dataAgeSeconds(
                                calculateDataAge(second, predictionTime))
                        .confidence(second.confidence().name())
                        .recentStopDelays(
                                getRecentStopDelays(second, predictionTime))
                        .build();

        return PredictionRequest.builder()
                .predictionTime(predictionTime)
                .interchangeStationCode(
                        key.interchangeStationCode())
                .minimumTransferMinutes(
                        key.minimumTransferMinutes())
                .firstTrain(firstFeatures)
                .secondTrain(secondFeatures)
                .weather(null)
                .build();
    }

    private ConnectionAssessment buildAssessment(
            ConnectionMonitoringGroup group,
            TrainStop firstStop,
            TrainStop secondStop,
            PredictionResponse response
    ) {
        ConnectionRiskLevel riskLevel =
                response == null
                        ? ConnectionRiskLevel.UNKNOWN
                        : parseEnum(
                        ConnectionRiskLevel.class,
                        response.riskLevel(),
                        ConnectionRiskLevel.UNKNOWN
                );

        DataConfidence confidence =
                response == null
                        ? DataConfidence.UNKNOWN
                        : parseEnum(
                        DataConfidence.class,
                        response.confidence(),
                        DataConfidence.UNKNOWN
                );

        Integer predictedSlack = response == null
                ? null
                : response.slackMinutes();

        if (predictedSlack == null) {
            riskLevel = ConnectionRiskLevel.UNKNOWN;
        }

        return ConnectionAssessment.builder()
                .monitoringGroupId(group.getId())
                .expectedArrival(
                        firstStop.getEffectiveArrival().orElse(null))
                .expectedDeparture(
                        secondStop.getEffectiveDeparture().orElse(null))
                .requiredTransferTime(Duration.ofMinutes(
                        group.getConnectionKey()
                                .minimumTransferMinutes()))
                .predictedSlackMinutes(predictedSlack)
                .predictionConfidence(confidence)
                .riskLevel(riskLevel)
                .assessedAt(clock.instant())
                .build();
    }

    private TrainStop findInterchange(
            TrainRunSnapshot snapshot,
            String stationCode
    ) {
        return snapshot.getPassengerStops()
                .stream()
                .filter(stop -> stop.stationCode()
                        .equalsIgnoreCase(stationCode))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Interchange station not found: " + stationCode
                ));
    }

    private Instant resolveArrival(TrainStop stop) {
        return stop.actualArrival() != null
                ? stop.actualArrival()
                : stop.estimatedArrival();
    }

    private Instant resolveDeparture(TrainStop stop) {
        return stop.actualDeparture() != null
                ? stop.actualDeparture()
                : stop.estimatedDeparture();
    }

    private Double calculateRemainingDistance(
            TrainRunSnapshot snapshot,
            TrainStop interchange
    ) {
        if (snapshot.distanceCoveredKm() == null
                || interchange.distanceKm() == null) {
            return null;
        }

        return Math.max(
                0.0,
                interchange.distanceKm()
                        - snapshot.distanceCoveredKm()
        );
    }

    private Integer calculateRemainingStops(
            TrainRunSnapshot snapshot,
            TrainStop interchange
    ) {
        return snapshot.getStop(snapshot.currentStationCode())
                .map(current -> Math.toIntExact(
                        snapshot.getPassengerStops()
                                .stream()
                                .filter(stop ->
                                        stop.sequence() > current.sequence())
                                .filter(stop ->
                                        stop.sequence() <= interchange.sequence())
                                .count()
                ))
                .orElse(null);
    }

    private Long calculateDataAge(
            TrainRunSnapshot snapshot,
            Instant predictionTime
    ) {
        return snapshot.freshness()
                .getAge(predictionTime)
                .filter(age -> !age.isNegative())
                .map(Duration::toSeconds)
                .orElse(null);
    }

    private List<Integer> getRecentStopDelays(
            TrainRunSnapshot snapshot,
            Instant predictionTime
    ) {
        List<Integer> delays = snapshot.getReportedStops()
                .stream()
                .sorted(Comparator.comparingInt(TrainStop::sequence))
                .map(stop -> {
                    if (stop.actualDeparture() != null
                            && !stop.actualDeparture()
                            .isAfter(predictionTime)) {
                        return stop.departureDelayMinutes();
                    }

                    if (stop.actualArrival() != null
                            && !stop.actualArrival()
                            .isAfter(predictionTime)) {
                        return stop.arrivalDelayMinutes();
                    }

                    return null;
                })
                .filter(Objects::nonNull)
                .toList();

        return delays.subList(
                Math.max(0, delays.size() - 3),
                delays.size()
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
