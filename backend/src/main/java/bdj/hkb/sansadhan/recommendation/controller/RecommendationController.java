package bdj.hkb.sansadhan.recommendation.controller;

import bdj.hkb.sansadhan.railway.model.TrainRouteOption;
import bdj.hkb.sansadhan.recommendation.service.RecommendationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/journeys")
public class RecommendationController {

    private final RecommendationService recommendationService;

    @GetMapping("/{journeyId}/alternatives")
    public List<TrainRouteOption> getAlternatives(
            @SessionAttribute(name = "PASSENGER_SESSION_ID", required = false)
            UUID sessionId,
            @PathVariable UUID journeyId
    ) {
        if (sessionId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Passenger session not found");
        }

        return recommendationService.recommend(sessionId, journeyId);
    }
}
