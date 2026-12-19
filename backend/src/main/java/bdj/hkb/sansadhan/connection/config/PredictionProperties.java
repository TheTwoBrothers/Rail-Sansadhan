package bdj.hkb.sansadhan.connection.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "prediction")
public record PredictionProperties(
        String baseUrl,
        String endpoint,
        Duration connectionTimeout,
        Duration requestTimeout
) {
}
