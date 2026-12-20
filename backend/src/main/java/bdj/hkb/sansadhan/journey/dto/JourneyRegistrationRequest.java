package bdj.hkb.sansadhan.journey.dto;

import bdj.hkb.sansadhan.railway.model.TrainRunId;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record JourneyRegistrationRequest(

        @Valid
        @NotNull
        TrainRunId firstTrain,

        @Valid
        @NotNull
        TrainRunId secondTrain,

        @NotBlank
        String boardingStationCode,

        @NotBlank
        String interchangeStationCode,

        @NotBlank
        String destinationStationCode

) {
}
