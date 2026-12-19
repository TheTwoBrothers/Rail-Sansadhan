package bdj.hkb.sansadhan.journey.dto;

import bdj.hkb.sansadhan.railway.model.TrainRunId;

import java.util.List;

public record ConnectionDiscoveryResponse(
        TrainRunId firstTrain,
        TrainRunId secondTrain,
        List<ConnectionCandidate> candidates
) {
}
