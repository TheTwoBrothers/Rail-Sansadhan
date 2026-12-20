package bdj.hkb.sansadhan.railway.provider;

import bdj.hkb.sansadhan.railway.model.TrainRouteOption;
import bdj.hkb.sansadhan.railway.model.TrainRunId;
import bdj.hkb.sansadhan.railway.model.TrainRunSnapshot;

import java.time.LocalDate;
import java.util.List;

public interface RailwayDataProvider {
    TrainRunSnapshot getLiveStatus(TrainRunId runId);
    List<TrainRouteOption> getTrainOptions(
            String fromStationCode,
            String toStationCode,
            LocalDate journeyDate
    );
}
