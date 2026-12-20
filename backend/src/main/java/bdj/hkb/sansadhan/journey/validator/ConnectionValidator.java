package bdj.hkb.sansadhan.journey.validator;

import bdj.hkb.sansadhan.journey.dto.JourneyRegistrationRequest;
import bdj.hkb.sansadhan.railway.model.TrainRunSnapshot;
import bdj.hkb.sansadhan.railway.model.TrainStop;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ConnectionValidator {

    public void validate(
            JourneyRegistrationRequest request,
            TrainRunSnapshot first,
            TrainRunSnapshot second
    ) {
        validateTrainRuns(request, first, second);

        TrainStop boarding = requirePassengerStop(
                first,
                request.boardingStationCode()
        );

        TrainStop firstInterchange = requirePassengerStop(
                first,
                request.interchangeStationCode()
        );

        TrainStop secondInterchange = requirePassengerStop(
                second,
                request.interchangeStationCode()
        );

        TrainStop destination = requirePassengerStop(
                second,
                request.destinationStationCode()
        );

        validateStationSequence(boarding, firstInterchange);

        validateStationSequence(secondInterchange, destination);

        validateScheduledTimings(
                firstInterchange,
                secondInterchange
        );
    }

    private void validateTrainRuns(
            JourneyRegistrationRequest request,
            TrainRunSnapshot first,
            TrainRunSnapshot second
    ) {
        if (!request.firstTrain().equals(first.runId())
                || !request.secondTrain().equals(second.runId())) {
            throw new IllegalArgumentException(
                    "Train run mismatch"
            );
        }

        if (first.runId().equals(second.runId())) {
            throw new IllegalArgumentException(
                    "Both train runs cannot be identical"
            );
        }

        if (first.isCancelled() || second.isCancelled()) {
            throw new IllegalArgumentException(
                    "One or both trains are cancelled"
            );
        }
    }

    private TrainStop requirePassengerStop(
            TrainRunSnapshot snapshot,
            String stationCode
    ) {
        List<TrainStop> matches = snapshot.getPassengerStops()
                .stream()
                .filter(stop -> stop.stationCode()
                        .equalsIgnoreCase(stationCode.trim()))
                .toList();

        if (matches.size() != 1) {
            throw new IllegalArgumentException(
                    "Missing or ambiguous passenger stop: "
                            + stationCode
            );
        }

        return matches.getFirst();
    }

    private void validateStationSequence(
            TrainStop boarding,
            TrainStop destination
    ) {
        if (boarding.sequence() >= destination.sequence()) {
            throw new IllegalArgumentException(
                    "Invalid station sequence"
            );
        }

        if (boarding.scheduledDeparture() == null
                || destination.scheduledArrival() == null
                || !destination.scheduledArrival()
                .isAfter(boarding.scheduledDeparture())) {
            throw new IllegalArgumentException(
                    "Invalid journey leg timings"
            );
        }
    }

    private void validateScheduledTimings(
            TrainStop firstStop,
            TrainStop secondStop
    ) {
        if (firstStop.scheduledArrival() == null
                || secondStop.scheduledDeparture() == null) {
            throw new IllegalArgumentException(
                    "Missing interchange timings"
            );
        }

        if (!secondStop.scheduledDeparture()
                .isAfter(firstStop.scheduledArrival())) {
            throw new IllegalArgumentException(
                    "Invalid scheduled connection"
            );
        }
    }
}
