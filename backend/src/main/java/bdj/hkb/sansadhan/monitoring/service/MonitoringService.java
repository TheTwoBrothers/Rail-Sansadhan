package bdj.hkb.sansadhan.monitoring.service;

import bdj.hkb.sansadhan.connection.model.ConnectionAssessment;
import bdj.hkb.sansadhan.connection.model.enums.ConnectionRiskLevel;
import bdj.hkb.sansadhan.connection.service.ConnectionService;
import bdj.hkb.sansadhan.journey.model.enums.JourneyStatus;
import bdj.hkb.sansadhan.journey.service.JourneyService;
import bdj.hkb.sansadhan.monitoring.config.MonitoringProperties;
import bdj.hkb.sansadhan.monitoring.model.ConnectionKey;
import bdj.hkb.sansadhan.monitoring.model.ConnectionMonitoringGroup;
import bdj.hkb.sansadhan.monitoring.repository.ConnectionGroupRepository;
import bdj.hkb.sansadhan.notification.service.NotificationService;
import bdj.hkb.sansadhan.railway.model.TrainRunId;
import bdj.hkb.sansadhan.railway.model.TrainRunSnapshot;
import bdj.hkb.sansadhan.railway.model.TrainStop;
import bdj.hkb.sansadhan.railway.model.enums.DataConfidence;
import bdj.hkb.sansadhan.railway.service.RailwayDataService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Service
@RequiredArgsConstructor
public class MonitoringService {

    private final ConnectionGroupRepository connectionGroupRepository;
    private final RailwayDataService railwayDataService;
    private final ConnectionService connectionService;
    private final MonitoringProperties properties;
    private final Clock clock;
    private final NotificationService notificationService;
    private final JourneyService journeyService;

    private final AtomicBoolean running = new AtomicBoolean(false);

    @Scheduled(cron = "${monitoring.scheduler.cron:-}")
    public void scheduledMonitoring() {

        log.info("Starting scheduled monitoring cycle");

        monitorGroups();
    }

    public Optional<List<ConnectionAssessment>> monitorGroups() {

        if (!running.compareAndSet(false, true)) {
            return Optional.empty();
        }

        try {

            Instant now = clock.instant();

            journeyService.expireOverdueJourneys(now);

            notificationService.cleanupInactiveSubscriptions();

            notificationService.cleanupExpiredTopics(now);

            notificationService.cleanupInactiveSubscriptions();

            List<ConnectionMonitoringGroup> groups =
                    connectionGroupRepository.findActiveGroups(
                            JourneyStatus.MONITORING
                    );

            if (groups.isEmpty()) {
                return Optional.of(List.of());
            }

            Set<TrainRunId> trainRuns = collectTrainRuns(groups);

            Map<TrainRunId, TrainRunSnapshot> snapshots =
                    fetchSnapshots(trainRuns);

            List<ConnectionAssessment> assessments =
                    new ArrayList<>();


            for (ConnectionMonitoringGroup group : groups) {
                try {

                    ConnectionAssessment assessment =
                            monitorGroup(group, snapshots);

                    group.recordAssessment(assessment);

                    connectionGroupRepository.save(group);

                    assessments.add(assessment);

                    if (notificationService.publishAlert(
                            group,
                            assessment,
                            now,
                            false
                    )) {

                        Instant publishedAt = clock.instant();

                        Duration interval =
                                notificationService.calculateNotificationInterval(
                                        assessment,
                                        publishedAt
                                );

                        group.recordNotificationPublished(
                                assessment,
                                publishedAt,
                                interval
                        );

                        connectionGroupRepository.save(group);
                    }

                } catch (RuntimeException e) {
                    log.error(
                            "Monitoring failed for group {}",
                            group.getId(),
                            e
                    );
                }
            }

            log.info(
                    "Monitoring completed: groups={}, uniqueTrains={}, assessments={}",
                    groups.size(),
                    trainRuns.size(),
                    assessments.size()
            );

            return Optional.of(List.copyOf(assessments));

        } finally {
            running.set(false);
        }
    }

    private Set<TrainRunId> collectTrainRuns(
            List<ConnectionMonitoringGroup> groups
    ) {
        Set<TrainRunId> trainRuns = new LinkedHashSet<>();

        for (ConnectionMonitoringGroup group : groups) {
            ConnectionKey key = group.getConnectionKey();

            trainRuns.add(key.firstTrain());
            trainRuns.add(key.secondTrain());
        }

        return trainRuns;
    }

    private Map<TrainRunId, TrainRunSnapshot> fetchSnapshots(
            Set<TrainRunId> trainRuns
    ) {
        Map<TrainRunId, TrainRunSnapshot> snapshots =
                new HashMap<>();

        for (TrainRunId runId : trainRuns) {
            try {
                TrainRunSnapshot snapshot =
                        railwayDataService.getSnapshot(runId);

                snapshots.put(runId, snapshot);

            } catch (RuntimeException e) {
                log.warn(
                        "Unable to fetch snapshot for {}: {}",
                        runId,
                        e.getClass().getSimpleName()
                );
            }
        }

        return snapshots;
    }

    private ConnectionAssessment monitorGroup(
            ConnectionMonitoringGroup group,
            Map<TrainRunId, TrainRunSnapshot> snapshots
    ) {
        ConnectionKey key = group.getConnectionKey();

        TrainRunSnapshot first = snapshots.get(key.firstTrain());
        TrainRunSnapshot second = snapshots.get(key.secondTrain());

        if ((first != null && first.isCancelled())
                || (second != null && second.isCancelled())) {

            return createAssessment(
                    group,
                    ConnectionRiskLevel.CRITICAL
            );
        }

        if (first == null || second == null) {
            return createAssessment(
                    group,
                    ConnectionRiskLevel.UNKNOWN
            );
        }

        ConnectionAssessment assessment =
                connectionService.assess(group, first, second);

        if (assessment.riskLevel() == ConnectionRiskLevel.SAFE
                && hasStaleData(first, second)) {

            return assessment.toBuilder()
                    .riskLevel(ConnectionRiskLevel.UNKNOWN)
                    .predictionConfidence(DataConfidence.UNKNOWN)
                    .build();
        }

        return assessment;
    }

    private boolean hasStaleData(
            TrainRunSnapshot first,
            TrainRunSnapshot second
    ) {
        Instant now = clock.instant();

        return first.freshness().isStale(
                now,
                properties.maxObservationAge()
        ) || second.freshness().isStale(
                now,
                properties.maxObservationAge()
        );
    }

    private ConnectionAssessment createAssessment(
            ConnectionMonitoringGroup group,
            ConnectionRiskLevel riskLevel
    ) {
        return ConnectionAssessment.builder()
                .monitoringGroupId(group.getId())
                .requiredTransferTime(
                        Duration.ofMinutes(group.getConnectionKey()
                                .minimumTransferMinutes())
                )
                .riskLevel(riskLevel)
                .predictionConfidence(DataConfidence.UNKNOWN)
                .assessedAt(clock.instant())
                .build();
    }

    private Optional<Instant> getConfirmedDeparture(
            ConnectionMonitoringGroup group,
            Map<TrainRunId, TrainRunSnapshot> snapshots,
            Instant now
    ) {

        ConnectionKey key = group.getConnectionKey();

        TrainRunSnapshot second = snapshots.get(key.secondTrain());

        if (second == null || second.isCancelled()) {
            return Optional.empty();
        }

        return second.getStop(key.interchangeStationCode())
                .filter(stop -> !stop.diverted())
                .filter(TrainStop::hasDeparted)
                .map(TrainStop::actualDeparture)
                .filter(departure -> !departure.isAfter(now));
    }

}