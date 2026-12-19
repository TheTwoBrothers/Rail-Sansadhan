package bdj.hkb.sansadhan.railway.dto.railcore;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RailCoreTrainDTO(
        @JsonProperty("train_number")
        String trainNumber,

        @JsonProperty("train_name")
        String trainName,

        @JsonProperty("train_type")
        String trainType,

        @JsonProperty("journey_date")
        LocalDate journeyDate,

        @JsonProperty("start_date")
        LocalDate startDate,

        @JsonProperty("delay_minutes")
        Integer delayMinutes,

        @JsonProperty("last_reported_at")
        OffsetDateTime lastReportedAt,

        String status,

        String confidence,

        @JsonProperty("source_station_code")
        String sourceStationCode,

        @JsonProperty("destination_station_code")
        String destinationStationCode,

        @JsonProperty("current_station_code")
        String currentStationCode,

        @JsonProperty("next_station_code")
        String nextStationCode,

        @JsonProperty("total_distance_km")
        Double totalDistanceKm,

        @JsonProperty("distance_covered_km")
        Double distanceCoveredKm,

        RailCoreCancellationDTO cancellation,

        RailCoreFreshnessDTO freshness,

        List<RailCoreStopDTO> stations
) {
}
