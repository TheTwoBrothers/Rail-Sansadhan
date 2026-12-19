package bdj.hkb.sansadhan.railway.dto.railcore;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RailCoreFreshnessDTO(
        @JsonProperty("retrieved_at")
        OffsetDateTime retrievedAt,

        @JsonProperty("last_reported_at")
        OffsetDateTime lastReportedAt,

        @JsonProperty("age_seconds")
        Long ageSeconds,

        String state,

        @JsonProperty("railcore_cache")
        String railcoreCache
) {
}
