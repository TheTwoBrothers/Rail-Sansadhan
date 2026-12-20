package bdj.hkb.sansadhan.monitoring.repository;

import bdj.hkb.sansadhan.journey.model.enums.JourneyStatus;
import bdj.hkb.sansadhan.monitoring.model.ConnectionKey;
import bdj.hkb.sansadhan.monitoring.model.ConnectionMonitoringGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConnectionGroupRepository extends JpaRepository<ConnectionMonitoringGroup, UUID> {

    List<ConnectionMonitoringGroup> findBySnsTopicArnIsNotNull();

    @Modifying
    @Transactional
    @Query("""
    UPDATE ConnectionMonitoringGroup g
    SET g.snsTopicArn = NULL,
        g.lastNotifiedAt = NULL,
        g.nextNotificationAt = NULL,
        g.lastPublishedRiskLevel = NULL,
        g.updatedAt = :now
    WHERE g.id = :groupId
    AND g.snsTopicArn = :topicArn
    """)
    int clearTopicArn(
            @Param("groupId") UUID groupId,
            @Param("topicArn") String topicArn,
            @Param("now") Instant now
    );

    Optional<ConnectionMonitoringGroup> findByConnectionKey(
            ConnectionKey key
    );

    @Modifying
    @Query(value = """
            INSERT INTO connection_monitoring_groups (
                id,
                first_train_number,
                first_origin_date,
                second_train_number,
                second_origin_date,
                interchange_station_code,
                destination_station_code,
                minimum_transfer_minutes,
                created_at,
                updated_at
            )
            VALUES (
                :id,
                :firstTrainNumber,
                :firstOriginDate,
                :secondTrainNumber,
                :secondOriginDate,
                :interchangeStationCode,
                :destinationStationCode,
                :minimumTransferMinutes,
                :now,
                :now
            )
            ON CONFLICT ON CONSTRAINT uk_connection_group_key
            DO NOTHING
            """, nativeQuery = true)
    int createIfAbsent(
            @Param("id") UUID id,
            @Param("firstTrainNumber") String firstTrainNumber,
            @Param("firstOriginDate") LocalDate firstOriginDate,
            @Param("secondTrainNumber") String secondTrainNumber,
            @Param("secondOriginDate") LocalDate secondOriginDate,
            @Param("interchangeStationCode") String interchangeStationCode,
            @Param("destinationStationCode") String destinationStationCode,
            @Param("minimumTransferMinutes") int minimumTransferMinutes,
            @Param("now") Instant now
    );

    @Query("""
            SELECT g FROM ConnectionMonitoringGroup g
            WHERE EXISTS (
                SELECT j.id FROM Journey j
                WHERE j.monitoringGroupId = g.id
                AND j.status = :status
            )
            """)
    List<ConnectionMonitoringGroup> findActiveGroups(
            @Param("status") JourneyStatus status
    );

    @Modifying
    @Transactional
    @Query("""
    UPDATE ConnectionMonitoringGroup g
    SET g.snsTopicArn = :topicArn
    WHERE g.id = :groupId
    AND g.snsTopicArn IS NULL
    """)
    int assignTopicArn(
            @Param("groupId") UUID groupId,
            @Param("topicArn") String topicArn
    );
}
