package bdj.hkb.sansadhan.connection.client;

import bdj.hkb.sansadhan.connection.config.PredictionProperties;
import bdj.hkb.sansadhan.connection.dto.PredictionRequest;
import bdj.hkb.sansadhan.connection.dto.PredictionResponse;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

@Component
public class PredictionClient {
    private final RestClient restClient;
    private final String endpoint;

    public PredictionClient(
            RestClient.Builder builder,
            PredictionProperties properties
    ) {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(properties.connectionTimeout())
                .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);

        requestFactory.setReadTimeout(
                properties.requestTimeout()
        );

        this.endpoint = properties.endpoint();

        this.restClient = builder
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    public PredictionResponse predict(PredictionRequest request) {

        return restClient.post()
                .uri(endpoint)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(PredictionResponse.class);
    }
}
