package bdj.hkb.sansadhan.monitoring.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "monitoring")
public record MonitoringProperties(
        Duration maxObservationAge
) {
}
