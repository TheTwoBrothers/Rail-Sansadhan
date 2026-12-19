package bdj.hkb.sansadhan.journey.controller;

import bdj.hkb.sansadhan.journey.dto.ConnectionDiscoveryRequest;
import bdj.hkb.sansadhan.journey.dto.ConnectionDiscoveryResponse;
import bdj.hkb.sansadhan.journey.dto.JourneyRegistrationRequest;
import bdj.hkb.sansadhan.journey.dto.JourneyResponse;
import bdj.hkb.sansadhan.journey.service.ConnectionDiscoveryService;
import bdj.hkb.sansadhan.journey.service.JourneyService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/journeys")
@RequiredArgsConstructor
public class JourneyController {

    private final ConnectionDiscoveryService discoveryService;
    private static final String PASSENGER_SESSION_ID =
            "PASSENGER_SESSION_ID";

    private final JourneyService journeyService;

    @PostMapping("/connections/discover")
    public ConnectionDiscoveryResponse discoverConnections(
            @Valid @RequestBody ConnectionDiscoveryRequest request
    ) {
        return discoveryService.discover(request);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JourneyResponse registerJourney(
            @Valid @RequestBody JourneyRegistrationRequest request,
            HttpSession session
    ) {
        return journeyService.register(
                getSessionId(session),
                request
        );
    }

    @GetMapping("/{journeyId}")
    public ResponseEntity<JourneyResponse> getJourney(
            @PathVariable UUID journeyId,
            HttpSession session
    ) {
        return ResponseEntity.of(
                journeyService.getJourney(
                        getSessionId(session),
                        journeyId
                )
        );
    }

    @GetMapping
    public List<JourneyResponse> getJourneys(
            HttpSession session
    ) {
        return journeyService.getJourneys(
                getSessionId(session)
        );
    }

    @DeleteMapping("/{journeyId}")
    public ResponseEntity<Void> cancelJourney(
            @PathVariable UUID journeyId,
            HttpSession session
    ) {
        boolean cancelled = journeyService.cancelJourney(
                getSessionId(session),
                journeyId
        );

        return cancelled
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }

    private UUID getSessionId(HttpSession session) {

        UUID sessionId = (UUID) session.getAttribute(
                PASSENGER_SESSION_ID
        );

        if (sessionId == null) {
            sessionId = UUID.randomUUID();

            session.setAttribute(
                    PASSENGER_SESSION_ID,
                    sessionId
            );
        }

        return sessionId;
    }
}
