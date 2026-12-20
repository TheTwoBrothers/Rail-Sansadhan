package bdj.hkb.sansadhan.railway.controller;

import bdj.hkb.sansadhan.railway.model.TrainRouteOption;
import bdj.hkb.sansadhan.railway.model.TrainRunId;
import bdj.hkb.sansadhan.railway.model.TrainRunSnapshot;
import bdj.hkb.sansadhan.railway.service.RailwayDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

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

    @GetMapping("/routes")
    public List<TrainRouteOption> getTrainOptions(
            @RequestParam String from,
            @RequestParam String to,
            @RequestParam LocalDate date
    ) {
        return railwayDataService.getTrainOptions(
                from,
                to,
                date
        );
    }

}
