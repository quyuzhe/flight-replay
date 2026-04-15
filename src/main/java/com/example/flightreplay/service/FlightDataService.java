package com.example.flightreplay.service;

import com.example.flightreplay.model.FlightFrame;
import com.example.flightreplay.storage.FlightLogService;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class FlightDataService {

    private final SimpMessagingTemplate messagingTemplate;
    private final FlightLogService flightLogService;

    public FlightDataService(SimpMessagingTemplate messagingTemplate, FlightLogService flightLogService) {
        this.messagingTemplate = messagingTemplate;
        this.flightLogService = flightLogService;
    }

    public void publishRealtime(FlightFrame frame) {
        flightLogService.save(frame);
        messagingTemplate.convertAndSend("/topic/flight/realtime", frame);
    }

    public void publishReplay(FlightFrame frame) {
        messagingTemplate.convertAndSend("/topic/flight/replay", frame);
    }

    public void publishReplayStatus(Map<String, Object> status) {
        messagingTemplate.convertAndSend("/topic/flight/replay/status", status);
    }
}
