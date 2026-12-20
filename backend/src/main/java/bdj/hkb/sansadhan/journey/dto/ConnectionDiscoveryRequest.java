package bdj.hkb.sansadhan.journey.dto;

import bdj.hkb.sansadhan.railway.model.TrainRunId;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record ConnectionDiscoveryRequest(
        @Valid
        @NotNull
        TrainRunId firstTrain,

        @Valid
        @NotNull
        TrainRunId secondTrain
) {
}
