package bdj.hkb.sansadhan.railway.service;

import bdj.hkb.sansadhan.railway.model.TrainRouteOption;
import bdj.hkb.sansadhan.railway.model.TrainRunId;
import bdj.hkb.sansadhan.railway.model.TrainRunSnapshot;
import bdj.hkb.sansadhan.railway.provider.RailwayDataProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RailwayDataService {

    private final RailwayDataProvider dataProvider;

    public TrainRunSnapshot getSnapshot(TrainRunId runId) {
        return dataProvider.getLiveStatus(runId);
    }

    public List<TrainRouteOption> getTrainOptions(
            String fromStationCode,
            String toStationCode,
            LocalDate journeyDate
    ) {
        return dataProvider.getTrainOptions(
                        fromStationCode,
                        toStationCode,
                        journeyDate
                )
                .stream()
                .filter(train -> train.fromStationCode()
                        .equalsIgnoreCase(fromStationCode))
                .filter(train -> train.toStationCode()
                        .equalsIgnoreCase(toStationCode))
                .toList();
    }
}
