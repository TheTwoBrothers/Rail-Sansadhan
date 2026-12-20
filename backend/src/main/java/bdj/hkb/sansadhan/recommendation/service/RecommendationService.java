package bdj.hkb.sansadhan.recommendation.service;

import bdj.hkb.sansadhan.connection.model.ConnectionAssessment;
import bdj.hkb.sansadhan.journey.dto.JourneyResponse;
import bdj.hkb.sansadhan.journey.model.enums.JourneyStatus;
import bdj.hkb.sansadhan.journey.service.JourneyService;
import bdj.hkb.sansadhan.monitoring.model.ConnectionKey;
import bdj.hkb.sansadhan.monitoring.model.ConnectionMonitoringGroup;
import bdj.hkb.sansadhan.monitoring.repository.ConnectionGroupRepository;
import bdj.hkb.sansadhan.railway.model.TrainRouteOption;
import bdj.hkb.sansadhan.railway.service.RailwayDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
public class RecommendationService {

    private static final ZoneId RAILWAY_ZONE =
            ZoneId.of("Asia/Kolkata");

    private static final int MAX_RECOMMENDATIONS = 3;

    private final JourneyService journeyService;
    private final ConnectionGroupRepository connectionGroupRepository;
    private final RailwayDataService railwayDataService;
    private final Clock clock;

    public List<TrainRouteOption> recommend(
            UUID sessionId,
            UUID journeyId
    ) {
        JourneyResponse journey =
                journeyService.getJourney(sessionId, journeyId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Journey not found"
                                )
                        );

        if (journey.status() != JourneyStatus.MONITORING
                || journey.monitoringGroupId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Journey is not being monitored"
            );
        }

        ConnectionMonitoringGroup group =
                connectionGroupRepository
                        .findById(journey.monitoringGroupId())
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Monitoring group not found"
                                )
                        );

        ConnectionAssessment assessment =
                group.getLatestAssessment();

        if (assessment == null
                || assessment.expectedArrival() == null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Connection assessment is not available"
            );
        }

        ConnectionKey key = group.getConnectionKey();

        Instant earliestDeparture =
                assessment.expectedArrival()
                        .plus(Duration.ofMinutes(
                                key.minimumTransferMinutes()
                        ));

        Instant now = clock.instant();

        if (earliestDeparture.isBefore(now)) {
            earliestDeparture = now;
        }

        LocalDate searchDate = earliestDeparture
                .atZone(RAILWAY_ZONE)
                .toLocalDate();

        LocalDate originalDepartureDate =
                journey.connections()
                        .getFirst()
                        .scheduledDeparture()
                        .atZone(RAILWAY_ZONE)
                        .toLocalDate();

        List<TrainRouteOption> candidates =
                new ArrayList<>(
                        findFeasibleTrains(
                                key,
                                searchDate,
                                earliestDeparture,
                                originalDepartureDate
                        )
                );

        if (candidates.size() < MAX_RECOMMENDATIONS) {

            candidates.addAll(
                    findFeasibleTrains(
                            key,
                            searchDate.plusDays(1),
                            earliestDeparture,
                            originalDepartureDate
                    )
            );
        }

        return candidates.stream()
                .sorted(Comparator.comparing(
                        TrainRouteOption::scheduledArrival
                ))
                .limit(MAX_RECOMMENDATIONS)
                .toList();
    }

    private List<TrainRouteOption> findFeasibleTrains(
            ConnectionKey key,
            LocalDate searchDate,
            Instant earliestDeparture,
            LocalDate originalDepartureDate
    ) {
        return railwayDataService.getTrainOptions(
                        key.interchangeStationCode(),
                        key.destinationStationCode(),
                        searchDate
                )
                .stream()
                .filter(train ->
                        !train.scheduledDeparture()
                                .isBefore(earliestDeparture)
                )
                .filter(train ->
                        !(train.trainNumber().equals(
                                key.secondTrain().trainNumber()
                        ) && searchDate.equals(
                                originalDepartureDate
                        ))
                )
                .toList();
    }
}