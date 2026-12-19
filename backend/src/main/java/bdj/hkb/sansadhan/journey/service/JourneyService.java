package bdj.hkb.sansadhan.journey.service;

import bdj.hkb.sansadhan.journey.config.JourneyProperties;
import bdj.hkb.sansadhan.journey.dto.JourneyRegistrationRequest;
import bdj.hkb.sansadhan.journey.dto.JourneyResponse;
import bdj.hkb.sansadhan.journey.model.Connection;
import bdj.hkb.sansadhan.journey.model.Journey;
import bdj.hkb.sansadhan.journey.model.JourneyLeg;
import bdj.hkb.sansadhan.journey.repository.JourneyRepository;
import bdj.hkb.sansadhan.journey.validator.ConnectionValidator;
import bdj.hkb.sansadhan.railway.model.TrainRunSnapshot;
import bdj.hkb.sansadhan.railway.model.TrainStop;
import bdj.hkb.sansadhan.railway.service.RailwayDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JourneyService {

    private final JourneyRepository journeyRepository;
    private final RailwayDataService railwayDataService;
    private final ConnectionValidator connectionValidator;
    private final JourneyProperties properties;
    private final Clock clock;

    public JourneyResponse register(
            UUID sessionId,
            JourneyRegistrationRequest request
    ) {
        TrainRunSnapshot first = railwayDataService
                .getSnapshot(request.firstTrain());

        TrainRunSnapshot second = railwayDataService
                .getSnapshot(request.secondTrain());

        connectionValidator.validate(request, first, second);

        Journey journey = buildJourney(
                sessionId,
                request,
                first,
                second
        );

        return JourneyResponse.from(
                journeyRepository.save(journey)
        );
    }

    @Transactional(readOnly = true)
    public Optional<JourneyResponse> getJourney(
            UUID sessionId,
            UUID journeyId
    ) {
        return journeyRepository
                .findByIdAndSessionId(journeyId, sessionId)
                .map(JourneyResponse::from);
    }

    @Transactional(readOnly = true)
    public List<JourneyResponse> getJourneys(UUID sessionId) {
        return journeyRepository.findBySessionId(sessionId)
                .stream()
                .map(JourneyResponse::from)
                .toList();
    }

    @Transactional
    public boolean cancelJourney(
            UUID sessionId,
            UUID journeyId
    ) {
        Optional<Journey> result = journeyRepository
                .findByIdAndSessionId(journeyId, sessionId);

        if (result.isEmpty()) {
            return false;
        }

        Journey journey = result.get();

        journey.cancel(clock.instant());

        return true;
    }

    private Journey buildJourney(
            UUID sessionId,
            JourneyRegistrationRequest request,
            TrainRunSnapshot first,
            TrainRunSnapshot second
    ) {
        TrainStop boarding = findPassengerStop(
                first,
                request.boardingStationCode()
        );

        TrainStop firstInterchange = findPassengerStop(
                first,
                request.interchangeStationCode()
        );

        TrainStop secondInterchange = findPassengerStop(
                second,
                request.interchangeStationCode()
        );

        TrainStop destination = findPassengerStop(
                second,
                request.destinationStationCode()
        );

        JourneyLeg firstLeg = JourneyLeg.builder()
                .id(UUID.randomUUID())
                .sequence(1)
                .runId(first.runId())
                .boardingStationCode(boarding.stationCode())
                .destinationStationCode(firstInterchange.stationCode())
                .scheduledBoardingTime(boarding.scheduledDeparture())
                .scheduledArrivalTime(firstInterchange.scheduledArrival())
                .build();

        JourneyLeg secondLeg = JourneyLeg.builder()
                .id(UUID.randomUUID())
                .sequence(2)
                .runId(second.runId())
                .boardingStationCode(secondInterchange.stationCode())
                .destinationStationCode(destination.stationCode())
                .scheduledBoardingTime(secondInterchange.scheduledDeparture())
                .scheduledArrivalTime(destination.scheduledArrival())
                .build();

        Connection connection = Connection.builder()
                .id(UUID.randomUUID())
                .arrivingLegId(firstLeg.id())
                .departingLegId(secondLeg.id())
                .stationCode(firstInterchange.stationCode())
                .scheduledArrival(firstInterchange.scheduledArrival())
                .scheduledDeparture(secondInterchange.scheduledDeparture())
                .minimumTransferTime(properties.defaultTransferTime())
                .build();

        return new Journey(
                sessionId,
                List.of(firstLeg, secondLeg),
                List.of(connection),
                clock.instant()
        );
    }

    private TrainStop findPassengerStop(
            TrainRunSnapshot snapshot,
            String stationCode
    ) {
        return snapshot.getPassengerStops()
                .stream()
                .filter(stop -> stop.stationCode()
                        .equalsIgnoreCase(stationCode.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Passenger stop not found: " + stationCode
                ));
    }
}
