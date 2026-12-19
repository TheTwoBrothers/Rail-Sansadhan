package bdj.hkb.sansadhan.railway.service;

import bdj.hkb.sansadhan.railway.model.TrainRunId;
import bdj.hkb.sansadhan.railway.model.TrainRunSnapshot;
import bdj.hkb.sansadhan.railway.provider.RailwayDataProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RailwayDataService {

    private final RailwayDataProvider dataProvider;

    public TrainRunSnapshot getSnapshot(TrainRunId runId) {
        return dataProvider.getLiveStatus(runId);
    }
}
