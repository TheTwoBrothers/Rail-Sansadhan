package bdj.hkb.sansadhan.monitoring.model;

import bdj.hkb.sansadhan.railway.model.TrainRunId;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;

import java.util.Locale;
import java.util.Objects;

@Embeddable
public record ConnectionKey(
        @Embedded
        TrainRunId firstTrain,

        @Embedded
        TrainRunId secondTrain,

        String interchangeStationCode,

        String destinationStationCode,

        int minimumTransferMinutes
) {
    public ConnectionKey {
        Objects.requireNonNull(firstTrain);
        Objects.requireNonNull(secondTrain);

        if (firstTrain.equals(secondTrain)) {
            throw new IllegalArgumentException(
                    "Both train runs cannot be identical"
            );
        }

        if (minimumTransferMinutes < 0) {
            throw new IllegalArgumentException(
                    "Transfer time cannot be negative"
            );
        }

        interchangeStationCode = normalize(interchangeStationCode);
        destinationStationCode = normalize(destinationStationCode);
    }

    private static String normalize(String stationCode) {
        if (stationCode == null || stationCode.isBlank()) {
            throw new IllegalArgumentException(
                    "Station code cannot be empty"
            );
        }

        return stationCode.trim().toUpperCase(Locale.ROOT);
    }
}
