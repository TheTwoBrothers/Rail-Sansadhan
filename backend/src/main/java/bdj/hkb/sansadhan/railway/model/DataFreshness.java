package bdj.hkb.sansadhan.railway.model;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

public record DataFreshness(
        Instant lastReportedAt,
        Instant retrievedAt,
        Instant fetchedAt
) {

    public Optional<Duration> getAge(Instant now) {
        if (lastReportedAt == null) {
            return Optional.empty();
        }

        return Optional.of(
                Duration.between(lastReportedAt, now)
        );
    }

    public boolean isStale(Instant now, Duration threshold) {
        return getAge(now)
                .map(age -> age.isNegative()
                        || age.compareTo(threshold) >= 0)
                .orElse(true);
    }
}
