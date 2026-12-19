package bdj.hkb.sansadhan.journey.dto;

import bdj.hkb.sansadhan.railway.model.TrainStop;

import java.time.Duration;

public record ConnectionCandidate(
        String stationCode,
        String stationName,
        TrainStop firstTrainStop,
        TrainStop secondTrainStop,
        Duration scheduledTransferWindow,
        Duration estimatedTransferWindow
) {
}
