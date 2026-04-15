package com.example.flightreplay.controller;

import com.example.flightreplay.service.ReplayService;
import com.example.flightreplay.storage.FlightLogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/replay")
public class ReplayController {

    private final ReplayService replayService;
    private final FlightLogService flightLogService;

    public ReplayController(ReplayService replayService, FlightLogService flightLogService) {
        this.replayService = replayService;
        this.flightLogService = flightLogService;
    }

    @GetMapping("/dates")
    public Object dates() {
        return flightLogService.listReplayDates();
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        return replayService.snapshot();
    }

    @PostMapping("/start")
    public Map<String, Object> start(@RequestParam String date,
                                     @RequestParam(defaultValue = "1.0") double speed) {
        int frames = replayService.replay(date, speed);
        return Map.of("success", true, "frames", frames, "replaying", replayService.isReplaying());
    }

    @PostMapping("/pause")
    public Map<String, Object> pause() {
        Map<String, Object> status = replayService.pause();
        return Map.of("success", true, "status", status);
    }

    @PostMapping("/resume")
    public Map<String, Object> resume() {
        Map<String, Object> status = replayService.resume();
        return Map.of("success", true, "status", status);
    }

    @PostMapping("/stop")
    public Map<String, Object> stop() {
        replayService.stop();
        return Map.of("success", true, "replaying", replayService.isReplaying());
    }
}
