package bdj.hkb.sansadhan.journey.service;

import bdj.hkb.sansadhan.journey.dto.ConnectionCandidate;
import bdj.hkb.sansadhan.journey.dto.ConnectionDiscoveryRequest;
import bdj.hkb.sansadhan.journey.dto.ConnectionDiscoveryResponse;
import bdj.hkb.sansadhan.railway.model.TrainRunSnapshot;
import bdj.hkb.sansadhan.railway.model.TrainStop;
import bdj.hkb.sansadhan.railway.service.RailwayDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ConnectionDiscoveryService {

    private final RailwayDataService railwayDataService;

    public ConnectionDiscoveryResponse discover(
            ConnectionDiscoveryRequest request
    ) {
        if (request.firstTrain().equals(request.secondTrain())) {
            throw new IllegalArgumentException(
                    "Both train runs cannot be identical"
            );
        }

        TrainRunSnapshot first = railwayDataService
                .getSnapshot(request.firstTrain());

        TrainRunSnapshot second = railwayDataService
                .getSnapshot(request.secondTrain());

        if (first.isCancelled() || second.isCancelled()) {
            throw new IllegalArgumentException(
                    "One or both trains are cancelled"
            );
        }

        return new ConnectionDiscoveryResponse(
                first.runId(),
                second.runId(),
                findCandidates(first, second)
        );
    }

    private List<ConnectionCandidate> findCandidates(
            TrainRunSnapshot first,
            TrainRunSnapshot second
    ) {
        List<ConnectionCandidate> candidates = new ArrayList<>();

        Map<String, List<TrainStop>> secondTrainStops =
                second.getPassengerStops()
                        .stream()
                        .collect(Collectors.groupingBy(
                                stop -> normalize(stop.stationCode())
                        ));

        for (TrainStop firstStop : first.getPassengerStops()) {

            List<TrainStop> matchingStops = secondTrainStops
                    .getOrDefault(
                            normalize(firstStop.stationCode()),
                            List.of()
                    );

            for (TrainStop secondStop : matchingStops) {

                Instant arrival = firstStop.scheduledArrival();
                Instant departure = secondStop.scheduledDeparture();

                if (arrival == null || departure == null
                        || !departure.isAfter(arrival)) {
                    continue;
                }

                Duration scheduledWindow =
                        Duration.between(arrival, departure);

                Duration estimatedWindow =
                        calculateEstimatedWindow(
                                firstStop,
                                secondStop
                        );

                candidates.add(new ConnectionCandidate(
                        firstStop.stationCode(),
                        firstStop.stationName(),
                        firstStop,
                        secondStop,
                        scheduledWindow,
                        estimatedWindow
                ));
            }
        }

        return candidates;
    }

    private Duration calculateEstimatedWindow(
            TrainStop firstStop,
            TrainStop secondStop
    ) {
        Instant arrival = firstStop.actualArrival() != null
                ? firstStop.actualArrival()
                : firstStop.estimatedArrival();

        Instant departure = secondStop.actualDeparture() != null
                ? secondStop.actualDeparture()
                : secondStop.estimatedDeparture();

        if (arrival == null || departure == null) {
            return null;
        }

        return Duration.between(arrival, departure);
    }

    private String normalize(String stationCode) {
        return stationCode.trim()
                .toUpperCase(Locale.ROOT);
    }
}
