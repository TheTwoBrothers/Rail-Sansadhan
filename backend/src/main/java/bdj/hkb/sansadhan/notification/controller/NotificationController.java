package bdj.hkb.sansadhan.notification.controller;

import bdj.hkb.sansadhan.notification.dto.NotificationSubscriptionRequest;
import bdj.hkb.sansadhan.notification.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @PostMapping("/subscribe")
    public ResponseEntity<Map<String, UUID>> subscribe(

            @SessionAttribute(
                    name = "PASSENGER_SESSION_ID",
                    required = false
            ) UUID sessionId,

            @Valid @RequestBody
            NotificationSubscriptionRequest request
    ) {

        if (sessionId == null) {
            return ResponseEntity.status(
                    HttpStatus.UNAUTHORIZED
            ).build();
        }

        UUID subscriptionId =
                notificationService.registerSubscription(
                        sessionId,
                        request
                );

        return ResponseEntity.ok(
                Map.of("subscriptionId", subscriptionId)
        );
    }
}
