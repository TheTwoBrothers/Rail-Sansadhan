package bdj.hkb.sansadhan.railway.dto.railcore;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RailCoreStopDTO(
        @JsonProperty("station_code")
        String stationCode,

        @JsonProperty("station_name")
        String stationName,

        Integer sequence,

        OffsetDateTime eta,

        OffsetDateTime etd,

        @JsonProperty("scheduled_arrival")
        OffsetDateTime scheduledArrival,

        @JsonProperty("scheduled_departure")
        OffsetDateTime scheduledDeparture,

        @JsonProperty("actual_arrival")
        OffsetDateTime actualArrival,

        @JsonProperty("actual_departure")
        OffsetDateTime actualDeparture,

        @JsonProperty("last_reported_at")
        OffsetDateTime lastReportedAt,

        @JsonProperty("delay_arrival_minutes")
        Integer arrivalDelayMinutes,

        @JsonProperty("delay_departure_minutes")
        Integer departureDelayMinutes,

        @JsonProperty("platform_number")
        String platformNumber,

        @JsonProperty("halt_minutes")
        Integer haltMinutes,

        @JsonProperty("distance_km")
        Double distanceKm,

        @JsonProperty("has_arrived")
        Boolean hasArrived,

        @JsonProperty("has_departed")
        Boolean hasDeparted,

        @JsonProperty("is_stopping")
        Boolean stopping,

        @JsonProperty("is_diverted")
        Boolean diverted,

        Boolean travelled,

        @JsonProperty("stop_type")
        String stopType,

        @JsonProperty("timing_basis")
        String timingBasis
) {
}
