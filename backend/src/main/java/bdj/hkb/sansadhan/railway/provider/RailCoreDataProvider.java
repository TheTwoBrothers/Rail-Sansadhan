package bdj.hkb.sansadhan.railway.provider;

import bdj.hkb.sansadhan.railway.client.RailCoreApiClient;
import bdj.hkb.sansadhan.railway.dto.railcore.RailCoreLiveResponse;
import bdj.hkb.sansadhan.railway.dto.railcore.RailCoreRouteResponse;
import bdj.hkb.sansadhan.railway.mapper.RailCoreResponseMapper;
import bdj.hkb.sansadhan.railway.model.TrainRouteOption;
import bdj.hkb.sansadhan.railway.model.TrainRunId;
import bdj.hkb.sansadhan.railway.model.TrainRunSnapshot;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
public class RailCoreDataProvider implements RailwayDataProvider{

    private final RailCoreApiClient apiClient;
    private final RailCoreResponseMapper responseMapper;
    private final Clock clock;


    @Override
    public TrainRunSnapshot getLiveStatus(TrainRunId runId) {
        RailCoreLiveResponse response =
                apiClient.fetchLiveStatus(runId);

        return responseMapper.toSnapshot(
                response,
                clock.instant()
        );
    }

    @Override
    public List<TrainRouteOption> getTrainOptions(
            String fromStationCode,
            String toStationCode,
            LocalDate journeyDate
    ) {
        RailCoreRouteResponse response =
                apiClient.fetchTrainOptions(
                        fromStationCode,
                        toStationCode,
                        journeyDate
                );

        return responseMapper.toRouteOptions(response);
    }


}
