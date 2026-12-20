package bdj.hkb.sansadhan.monitoring.controller;

import bdj.hkb.sansadhan.connection.model.ConnectionAssessment;
import bdj.hkb.sansadhan.journey.dto.JourneyResponse;
import bdj.hkb.sansadhan.journey.service.JourneyService;
import bdj.hkb.sansadhan.monitoring.model.ConnectionMonitoringGroup;
import bdj.hkb.sansadhan.monitoring.repository.ConnectionGroupRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/journeys")
public class JourneyAssessmentController {

    private final JourneyService journeyService;
    private final ConnectionGroupRepository connectionGroupRepository;

    @GetMapping("/{journeyId}/assessment")
    public ResponseEntity<ConnectionAssessment> getAssessment(
            @SessionAttribute(name = "PASSENGER_SESSION_ID", required = false)
            UUID sessionId,
            @PathVariable UUID journeyId
    ) {
        if (sessionId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Passenger session not found");
        }

        JourneyResponse journey = journeyService.getJourney(sessionId, journeyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Journey not found"));

        if (journey.monitoringGroupId() == null) {
            return ResponseEntity.noContent().build();
        }

        ConnectionMonitoringGroup group = connectionGroupRepository
                .findById(journey.monitoringGroupId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Monitoring group not found"));

        ConnectionAssessment assessment = group.getLatestAssessment();
        return assessment == null
                ? ResponseEntity.noContent().build()
                : ResponseEntity.ok(assessment);
    }
}
