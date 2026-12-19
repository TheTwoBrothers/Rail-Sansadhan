package bdj.hkb.sansadhan.connection.dto;

import lombok.Builder;

import java.time.Instant;
import java.util.List;

@Builder
public record PredictionRequest(
        Instant predictionTime,
        String interchangeStationCode,
        int minimumTransferMinutes,
        FirstTrainFeatures firstTrain,
        SecondTrainFeatures secondTrain,
        WeatherFeatures weather
) {
    @Builder
    public record FirstTrainFeatures(
            String trainNumber,
            String trainType,
            String currentStationCode,
            Integer currentDelayMinutes,
            Double remainingDistanceKm,
            Integer remainingStops,
            Instant scheduledArrival,
            Instant estimatedArrival,
            Long dataAgeSeconds,
            String confidence,
            List<Integer> recentStopDelays
    ) {}

    @Builder
    public record SecondTrainFeatures(
            String trainNumber,
            String trainType,
            Integer currentDelayMinutes,
            Double remainingDistanceKm,
            Integer remainingStops,
            Instant scheduledDeparture,
            Instant estimatedDeparture,
            Long dataAgeSeconds,
            String confidence,
            List<Integer> recentStopDelays
    ) {}

    @Builder
    public record WeatherFeatures(
            Double visibilityMeters,
            Double temperatureCelsius,
            Double rainfallMm
    ) {}
}
