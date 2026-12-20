package bdj.hkb.sansadhan.railway.model;

import lombok.Builder;

import java.time.Instant;
import java.util.List;

@Builder
public record TrainRouteOption(

        String trainNumber,
        String trainName,
        String trainType,

        String fromStationCode,
        String toStationCode,

        Instant scheduledDeparture,
        Instant scheduledArrival,

        int durationMinutes,

        List<String> classes,

        List<ClassAvailability> availability

) {

    public record ClassAvailability(
            String classCode,
            String status,
            Integer fare
    ) {}
}