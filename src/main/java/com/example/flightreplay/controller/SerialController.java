package com.example.flightreplay.controller;

import com.example.flightreplay.model.SerialOpenRequest;
import com.example.flightreplay.serial.SerialPortService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/serial")
public class SerialController {

    private final SerialPortService serialPortService;

    public SerialController(SerialPortService serialPortService) {
        this.serialPortService = serialPortService;
    }

    @GetMapping("/ports")
    public List<String> listPorts() {
        return serialPortService.listPorts();
    }

    @PostMapping("/open")
    public Map<String, Object> open(@RequestBody SerialOpenRequest request) {
        return Map.of("success", serialPortService.open(request));
    }

    @PostMapping("/close")
    public Map<String, Object> close() {
        serialPortService.close();
        return Map.of("success", true);
    }
}
