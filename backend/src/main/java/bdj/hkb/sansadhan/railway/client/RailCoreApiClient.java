package bdj.hkb.sansadhan.railway.client;

import bdj.hkb.sansadhan.railway.config.RailCoreProperties;
import bdj.hkb.sansadhan.railway.dto.railcore.RailCoreLiveResponse;
import bdj.hkb.sansadhan.railway.dto.railcore.RailCoreRouteResponse;
import bdj.hkb.sansadhan.railway.dto.railcore.RailCoreTrainDTO;
import bdj.hkb.sansadhan.railway.model.TrainRunId;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.LocalDate;

@Component
public class RailCoreApiClient {

    private final RestClient restClient;

    public RailCoreApiClient(
            RestClient.Builder builder,
            RailCoreProperties properties
    ) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.connectionTimeout())
                .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);

        requestFactory.setReadTimeout(properties.requestTimeout());

        this.restClient = builder
                .baseUrl(properties.baseUrl())
                .defaultHeader("X-Api-Key", properties.apiKey())
                .requestFactory(requestFactory)
                .build();
    }

    public RailCoreLiveResponse fetchLiveStatus(TrainRunId runId) {

        RailCoreLiveResponse response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/v1/trains/{trainNumber}/live")
                        .queryParam("date", runId.originDate())
                        .build(runId.trainNumber()))
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(RailCoreLiveResponse.class);

        if (response == null
                || !response.success()
                || response.data() == null) {
            throw new IllegalStateException(
                    "Invalid response received from RailCore"
            );
        }

        validateTrainRun(runId, response.data());

        return response;
    }

    public RailCoreRouteResponse fetchTrainOptions(
            String fromStationCode,
            String toStationCode,
            LocalDate journeyDate
    ) {
        return restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/v1/routes/trains")
                        .queryParam("from", fromStationCode)
                        .queryParam("to", toStationCode)
                        .queryParam("date", journeyDate)
                        .queryParam("quota", "GN")
                        .queryParam("match", "city")
                        .queryParam("trains", "all")
                        .build())
                .retrieve()
                .body(RailCoreRouteResponse.class);
    }

    private void validateTrainRun(
            TrainRunId requestedRun,
            RailCoreTrainDTO train
    ) {
        LocalDate returnedDate = train.startDate();

        if (!requestedRun.trainNumber()
                .equals(train.trainNumber())
                || !requestedRun.originDate()
                .equals(returnedDate)) {
            throw new IllegalStateException(
                    "RailCore returned a different train run"
            );
        }
    }

}
