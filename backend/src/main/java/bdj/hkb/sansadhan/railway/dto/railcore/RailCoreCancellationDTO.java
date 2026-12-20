package bdj.hkb.sansadhan.railway.dto.railcore;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RailCoreCancellationDTO(
        String status,

        @JsonProperty("fully_cancelled")
        Boolean fullyCancelled,

        String message
) {
}
