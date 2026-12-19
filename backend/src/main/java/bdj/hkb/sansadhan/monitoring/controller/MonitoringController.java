package bdj.hkb.sansadhan.monitoring.controller;

import bdj.hkb.sansadhan.connection.model.ConnectionAssessment;
import bdj.hkb.sansadhan.monitoring.service.MonitoringService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Profile("dev")
@RestController
@RequestMapping("/internal/monitoring")
@RequiredArgsConstructor
public class MonitoringController {

    private final MonitoringService monitoringService;

    @PostMapping("/trigger")
    public ResponseEntity<List<ConnectionAssessment>> triggerMonitoring() {

        return monitoringService.monitorGroups()
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity
                        .status(HttpStatus.CONFLICT)
                        .build());
    }
}
