package bdj.hkb.sansadhan.recommendation.controller;

import bdj.hkb.sansadhan.railway.model.TrainRouteOption;
import bdj.hkb.sansadhan.recommendation.service.RecommendationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/journeys")
public class RecommendationController {

    private final RecommendationService recommendationService;

    @GetMapping("/{journeyId}/alternatives")
    public List<TrainRouteOption> getAlternatives(
            @RequestHeader("X-Session-Id") UUID sessionId,
            @PathVariable UUID journeyId
    ) {
        return recommendationService.recommend(
                sessionId,
                journeyId
        );
    }
}
