package bdj.hkb.sansadhan.railway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "railway.railcore")
public record RailCoreProperties(
        String baseUrl,
        String apiKey,
        Duration connectionTimeout,
        Duration requestTimeout
) {
}
