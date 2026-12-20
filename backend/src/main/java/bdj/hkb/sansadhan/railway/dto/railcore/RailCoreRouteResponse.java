package bdj.hkb.sansadhan.railway.dto.railcore;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RailCoreRouteResponse (
        boolean success,
        RouteData data
){
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RouteData(

            @JsonProperty("from_station_code")
            String fromStationCode,

            @JsonProperty("to_station_code")
            String toStationCode,

            @JsonProperty("journey_date")
            LocalDate journeyDate,

            List<TrainData> trains
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TrainData(

            @JsonProperty("train_number")
            String trainNumber,

            @JsonProperty("train_name")
            String trainName,

            @JsonProperty("train_type")
            String trainType,

            @JsonProperty("from_station_code")
            String fromStationCode,

            @JsonProperty("to_station_code")
            String toStationCode,

            @JsonProperty("departure_time")
            LocalTime departureTime,

            @JsonProperty("arrival_time")
            LocalTime arrivalTime,

            @JsonProperty("duration_minutes")
            int durationMinutes,

            List<String> classes,

            @JsonProperty("availability_summary")
            List<AvailabilityData> availabilitySummary
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AvailabilityData(

            @JsonProperty("class_code")
            String classCode,

            String status,

            String text,

            Integer fare,

            String confidence,

            @JsonProperty("last_updated_at")
            String lastUpdatedAt
    ) {}
}
