package bdj.hkb.sansadhan.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record NotificationSubscriptionRequest(
        @NotNull
        UUID journeyId,

        @NotBlank
        @Size(max = 1024)
        String registrationToken
) {
}
