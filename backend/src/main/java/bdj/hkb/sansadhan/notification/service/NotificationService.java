package bdj.hkb.sansadhan.notification.service;

import bdj.hkb.sansadhan.connection.model.ConnectionAssessment;
import bdj.hkb.sansadhan.connection.model.enums.ConnectionRiskLevel;
import bdj.hkb.sansadhan.journey.model.Journey;
import bdj.hkb.sansadhan.journey.model.enums.JourneyStatus;
import bdj.hkb.sansadhan.journey.repository.JourneyRepository;
import bdj.hkb.sansadhan.monitoring.model.ConnectionMonitoringGroup;
import bdj.hkb.sansadhan.monitoring.repository.ConnectionGroupRepository;
import bdj.hkb.sansadhan.notification.config.SnsProperties;
import bdj.hkb.sansadhan.notification.dto.NotificationSubscriptionRequest;
import bdj.hkb.sansadhan.notification.model.Alert;
import bdj.hkb.sansadhan.notification.model.NotificationSubscription;
import bdj.hkb.sansadhan.notification.repository.AlertRepository;
import bdj.hkb.sansadhan.notification.repository.NotificationSubscriptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.sns.SnsClient;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final AlertRepository alertRepository;

    private final NotificationSubscriptionRepository subscriptionRepository;

    private final JourneyRepository journeyRepository;

    private final SnsClient snsClient;

    private final SnsProperties snsProperties;

    private final ConnectionGroupRepository connectionGroupRepository;

    private final Clock clock;

    private final JsonMapper jsonMapper;

    private static final Duration RECOVERY_COOLDOWN =
            Duration.ofMinutes(5);

    public boolean shouldNotify(
            ConnectionMonitoringGroup group,
            ConnectionAssessment assessment,
            Instant now
    ) {
        Instant lastNotifiedAt = group.getLastNotifiedAt();

        ConnectionRiskLevel previousRisk =
                group.getLastPublishedRiskLevel();

        ConnectionRiskLevel currentRisk =
                assessment.riskLevel();

        if (lastNotifiedAt == null || previousRisk == null) {
            return true;
        }

        if (isEscalation(previousRisk, currentRisk)) {
            return true;
        }

        if (previousRisk == ConnectionRiskLevel.SAFE
                && currentRisk == ConnectionRiskLevel.UNKNOWN) {
            return true;
        }

        if (isRecovery(previousRisk, currentRisk)) {
            return !now.isBefore(
                    lastNotifiedAt.plus(RECOVERY_COOLDOWN)
            );
        }

        Duration interval = calculateNotificationInterval(
                assessment,
                now
        );

        Instant nextNotificationAt =
                lastNotifiedAt.plus(interval);

        return !now.isBefore(nextNotificationAt);
    }

    public Duration calculateNotificationInterval(
            ConnectionAssessment assessment,
            Instant now
    ) {
        long remainingMinutes =
                calculateRemainingMinutes(assessment, now);

        return switch (assessment.riskLevel()) {

            case SAFE -> {
                if (remainingMinutes > 120) {
                    yield Duration.ofMinutes(30);
                }

                if (remainingMinutes >= 30) {
                    yield Duration.ofMinutes(15);
                }

                yield Duration.ofMinutes(10);
            }

            case AT_RISK, UNKNOWN -> {
                if (remainingMinutes > 120) {
                    yield Duration.ofMinutes(15);
                }

                if (remainingMinutes >= 30) {
                    yield Duration.ofMinutes(10);
                }

                yield Duration.ofMinutes(5);
            }

            case CRITICAL -> Duration.ofMinutes(5);
        };
    }

    private long calculateRemainingMinutes(
            ConnectionAssessment assessment,
            Instant now
    ) {
        if (assessment.expectedArrival() == null) {
            return 0;
        }

        return Math.max(
                0,
                Duration.between(
                        now,
                        assessment.expectedArrival()
                ).toMinutes()
        );
    }

    private boolean isEscalation(
            ConnectionRiskLevel previous,
            ConnectionRiskLevel current
    ) {
        return switch (current) {

            case CRITICAL ->
                    previous != ConnectionRiskLevel.CRITICAL;

            case AT_RISK ->
                    previous == ConnectionRiskLevel.SAFE
                            || previous == ConnectionRiskLevel.UNKNOWN;

            default -> false;
        };
    }

    private boolean isRecovery(
            ConnectionRiskLevel previous,
            ConnectionRiskLevel current
    ) {
        return previous != ConnectionRiskLevel.SAFE
                && current == ConnectionRiskLevel.SAFE;
    }

    public Alert createPendingAlert(
            ConnectionMonitoringGroup group,
            ConnectionAssessment assessment,
            Instant now
    ) {
        if (!group.getId().equals(assessment.monitoringGroupId())) {
            throw new IllegalArgumentException(
                    "Assessment does not belong to monitoring group"
            );
        }

        Alert alert = new Alert(
                group.getId(),
                assessment.riskLevel(),
                buildMessage(group, assessment),
                now
        );

        return alertRepository.save(alert);
    }

    private String buildMessage(
            ConnectionMonitoringGroup group,
            ConnectionAssessment assessment
    ) {
        String stationCode = group.getConnectionKey()
                .interchangeStationCode();

        String message = switch (assessment.riskLevel()) {

            case SAFE ->
                    "Your connection at " + stationCode
                            + " currently appears feasible.";

            case AT_RISK ->
                    "Your connection at " + stationCode
                            + " is at risk. Please check your journey.";

            case CRITICAL ->
                    "Your connection at " + stationCode
                            + " is at high risk or has been disrupted.";

            case UNKNOWN ->
                    "We cannot reliably assess your connection at "
                            + stationCode
                            + " due to unavailable or uncertain train information.";
        };

        Integer slack = assessment.predictedSlackMinutes();

        if (slack != null
                && assessment.riskLevel() != ConnectionRiskLevel.UNKNOWN) {
            message += " Estimated transfer slack: "
                    + slack + " minutes.";
        }

        return message;
    }

    public UUID registerSubscription(
            UUID sessionId,
            NotificationSubscriptionRequest request
    ) {
        Journey journey = journeyRepository
                .findByIdAndSessionId(
                        request.journeyId(),
                        sessionId
                )
                .orElseThrow(() -> new IllegalArgumentException(
                        "Journey not found"
                ));

        if (journey.isMonitoringExpired(clock.instant())) {
            throw new IllegalStateException(
                    "Connection monitoring deadline has passed"
            );
        }

        if (!journey.isActive()
                || journey.getMonitoringGroupId() == null) {

            throw new IllegalStateException(
                    "Journey is not being monitored"
            );
        }

        UUID groupId = journey.getMonitoringGroupId();

        NotificationSubscription subscription =
                subscriptionRepository
                        .findByMonitoringGroupIdAndRegistrationToken(
                                groupId,
                                request.registrationToken()
                        )
                        .map(existing -> {

                            if (!existing.getSessionId().equals(sessionId)) {
                                throw new IllegalStateException(
                                        "Device is already registered"
                                );
                            }

                            return existing;
                        })
                        .orElseGet(() ->
                                subscriptionRepository.save(
                                        new NotificationSubscription(
                                                sessionId,
                                                groupId,
                                                request.registrationToken(),
                                                clock.instant()
                                        )
                                )
                        );

        return completeSubscription(subscription);
    }

    private String createTopic(UUID groupId) {

        String topicName = snsProperties.topicPrefix()
                + "-" + groupId;

        return snsClient.createTopic(request ->
                request.name(topicName)
        ).topicArn();
    }

    private String registerDevice(String registrationToken) {

        return snsClient.createPlatformEndpoint(request ->
                request.platformApplicationArn(
                                snsProperties.platformApplicationArn()
                        )
                        .token(registrationToken)
        ).endpointArn();
    }

    private String subscribeToTopic(
            String topicArn,
            String endpointArn
    ) {

        String subscriptionArn = snsClient.subscribe(request ->
                request.topicArn(topicArn)
                        .protocol("application")
                        .endpoint(endpointArn)
        ).subscriptionArn();

        if (subscriptionArn == null
                || !subscriptionArn.startsWith("arn:")) {

            throw new IllegalStateException(
                    "SNS subscription was not confirmed"
            );
        }

        return subscriptionArn;
    }

    private UUID completeSubscription(
            NotificationSubscription subscription
    ) {

        if (subscription.isSubscribed()) {
            return subscription.getId();
        }

        UUID groupId = subscription.getMonitoringGroupId();

        ConnectionMonitoringGroup group =
                connectionGroupRepository.findById(groupId)
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Connection group not found"
                                )
                        );

        String topicArn = group.getSnsTopicArn();

        if (topicArn == null) {
            topicArn = createTopic(groupId);

            connectionGroupRepository.assignTopicArn(
                    groupId,
                    topicArn
            );
        }

        String endpointArn = registerDevice(
                subscription.getRegistrationToken()
        );

        String subscriptionArn = subscribeToTopic(
                topicArn,
                endpointArn
        );

        subscription.markSubscribed(
                endpointArn,
                subscriptionArn
        );

        subscriptionRepository.save(subscription);

        return subscription.getId();
    }

    private String buildSnsPayload(Alert alert) {

        String title = "Rail-Sansadhan: "
                + alert.getRiskLevel();

        Map<String, Object> notification = Map.of(
                "title", title,
                "body", alert.getMessage()
        );

        Map<String, Object> fcmPayload = Map.of(
                "fcmV1Message", Map.of(
                        "message", Map.of(
                                "notification", notification
                        )
                )
        );

        return jsonMapper.writeValueAsString(
                Map.of(
                        "default", alert.getMessage(),
                        "GCM", jsonMapper.writeValueAsString(fcmPayload)
                )
        );
    }

    public boolean publishAlert(
            ConnectionMonitoringGroup group,
            ConnectionAssessment assessment,
            Instant now,
            boolean finalAlert
    ) {
        String topicArn = group.getSnsTopicArn();

        if (topicArn == null) {
            return false;
        }

        boolean hasSubscribers = !subscriptionRepository
                .findByMonitoringGroupIdAndSnsSubscriptionArnIsNotNull(
                        group.getId()
                ).isEmpty();

        if (!hasSubscribers) {
            return false;
        }

        if (!shouldNotify(group, assessment, now)) {
            return false;
        }

        Alert alert = createPendingAlert(
                group,
                assessment,
                now
        );

        String messageId;

        try {
            String payload = buildSnsPayload(alert);

            messageId = snsClient.publish(request ->
                    request.topicArn(topicArn)
                            .messageStructure("json")
                            .message(payload)
            ).messageId();

        } catch (SdkException ex) {

            alert.markFailed();
            alertRepository.save(alert);

            log.error(
                    "SNS publication failed for group {}",
                    group.getId(),
                    ex
            );

            return false;
        }

        alert.markPublished(messageId, clock.instant());
        alertRepository.save(alert);

        log.info(
                "Alert published for group {}, messageId={}",
                group.getId(),
                messageId
        );

        return true;
    }

    public void cleanupInactiveSubscriptions() {

        Map<UUID, Set<UUID>> activeSessionsByGroup =
                journeyRepository.findByStatus(JourneyStatus.MONITORING)
                        .stream()
                        .filter(journey ->
                                journey.getMonitoringGroupId() != null)
                        .collect(Collectors.groupingBy(
                                Journey::getMonitoringGroupId,
                                Collectors.mapping(
                                        Journey::getSessionId,
                                        Collectors.toSet()
                                )
                        ));

        for (NotificationSubscription subscription
                : subscriptionRepository.findAll()) {

            Set<UUID> activeSessions =
                    activeSessionsByGroup.getOrDefault(
                            subscription.getMonitoringGroupId(),
                            Set.of()
                    );

            if (!activeSessions.contains(
                    subscription.getSessionId()
            )) {
                removeSubscription(subscription);
            }
        }
    }

    private void removeSubscription(
            NotificationSubscription subscription
    ) {

        String subscriptionArn =
                subscription.getSnsSubscriptionArn();

        if (subscriptionArn != null) {

            snsClient.unsubscribe(request ->
                    request.subscriptionArn(subscriptionArn)
            );
        }

        subscriptionRepository.delete(subscription);

        log.info(
                "Removed inactive subscription: {}",
                subscription.getId()
        );
    }

    public synchronized void cleanupExpiredTopics(Instant now) {

        List<ConnectionMonitoringGroup> groups =
                connectionGroupRepository
                        .findBySnsTopicArnIsNotNull();

        for (ConnectionMonitoringGroup group : groups) {

            List<Journey> journeys =
                    journeyRepository.findByMonitoringGroupId(
                            group.getId()
                    );

            if (journeys.isEmpty()) {
                continue;
            }

            boolean canDelete = journeys.stream()
                    .allMatch(journey ->
                            !journey.isActive()
                                    && journey.isMonitoringExpired(now)
                    );

            if (!canDelete) {
                continue;
            }

            if (!subscriptionRepository
                    .findByMonitoringGroupId(group.getId())
                    .isEmpty()) {
                continue;
            }

            String topicArn = group.getSnsTopicArn();

            snsClient.deleteTopic(request ->
                    request.topicArn(topicArn)
            );

            connectionGroupRepository.clearTopicArn(
                    group.getId(),
                    topicArn,
                    now
            );

            log.info(
                    "Deleted expired SNS topic for group {}",
                    group.getId()
            );
        }
    }
}
