package bdj.hkb.sansadhan.railway.model;

import jakarta.persistence.Embeddable;

import java.time.LocalDate;
import java.util.Objects;

@Embeddable
public record TrainRunId(
        String trainNumber,
        LocalDate originDate
) {
    public TrainRunId {
        if (trainNumber == null || trainNumber.isBlank()) {
            throw new IllegalArgumentException(
                    "Train number cannot be empty"
            );
        }

        trainNumber = trainNumber.trim();

        Objects.requireNonNull(
                originDate,
                "Origin date cannot be null"
        );
    }
}
