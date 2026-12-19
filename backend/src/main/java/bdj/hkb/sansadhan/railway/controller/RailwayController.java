package bdj.hkb.sansadhan.railway.controller;

import bdj.hkb.sansadhan.railway.model.TrainRunId;
import bdj.hkb.sansadhan.railway.model.TrainRunSnapshot;
import bdj.hkb.sansadhan.railway.service.RailwayDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/railway/trains")
@RequiredArgsConstructor
public class RailwayController {

    private final RailwayDataService railwayDataService;

    @GetMapping("/{trainNumber}/live")
    public TrainRunSnapshot getLiveStatus(

            @PathVariable String trainNumber,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate originDate

    ) {
        TrainRunId runId = new TrainRunId(
                trainNumber,
                originDate
        );

        return railwayDataService.getSnapshot(runId);
    }

}
