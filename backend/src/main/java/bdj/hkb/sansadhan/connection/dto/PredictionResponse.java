package bdj.hkb.sansadhan.connection.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PredictionResponse(
        String riskLevel,
        Integer slackMinutes,
        String confidence
) {
}
