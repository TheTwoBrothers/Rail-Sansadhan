package bdj.hkb.sansadhan.railway.provider;

import bdj.hkb.sansadhan.railway.model.TrainRunId;
import bdj.hkb.sansadhan.railway.model.TrainRunSnapshot;

public interface RailwayDataProvider {
    TrainRunSnapshot getLiveStatus(TrainRunId runId);
}
