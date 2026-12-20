package bdj.hkb.sansadhan.railway.dto.railcore;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RailCoreLiveResponse(
        boolean success,
        RailCoreTrainDTO data
) {
}
