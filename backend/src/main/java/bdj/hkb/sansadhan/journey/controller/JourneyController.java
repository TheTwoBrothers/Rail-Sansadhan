package bdj.hkb.sansadhan.journey.controller;

import bdj.hkb.sansadhan.journey.dto.ConnectionDiscoveryRequest;
import bdj.hkb.sansadhan.journey.dto.ConnectionDiscoveryResponse;
import bdj.hkb.sansadhan.journey.service.ConnectionDiscoveryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/journeys")
@RequiredArgsConstructor
public class JourneyController {

    private final ConnectionDiscoveryService discoveryService;

    @PostMapping("/connections/discover")
    public ConnectionDiscoveryResponse discoverConnections(
            @Valid @RequestBody ConnectionDiscoveryRequest request
    ) {
        return discoveryService.discover(request);
    }

}
