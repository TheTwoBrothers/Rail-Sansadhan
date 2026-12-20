package bdj.hkb.sansadhan.notification.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "aws.sns")
public record SnsProperties(
        String region,
        String platformApplicationArn,
        String topicPrefix
) {}
