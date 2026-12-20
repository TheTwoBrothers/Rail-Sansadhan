package bdj.hkb.sansadhan.journey.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "journey")
public record JourneyProperties(
        Duration defaultTransferTime
) {
}
