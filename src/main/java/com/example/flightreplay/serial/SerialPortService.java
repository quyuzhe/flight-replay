package com.example.flightreplay.serial;

import com.example.flightreplay.model.FlightFrame;
import com.example.flightreplay.model.SerialOpenRequest;
import com.example.flightreplay.parser.C22SentenceParser;
import com.example.flightreplay.service.FlightDataService;
import com.fazecast.jSerialComm.SerialPort;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class SerialPortService {

    private final C22SentenceParser parser;
    private final FlightDataService flightDataService;

    private SerialPort currentPort;
    private volatile boolean reading;

    public SerialPortService(C22SentenceParser parser, FlightDataService flightDataService) {
        this.parser = parser;
        this.flightDataService = flightDataService;
    }

    public List<String> listPorts() {
        return Arrays.stream(SerialPort.getCommPorts())
                .map(SerialPort::getSystemPortName)
                .collect(Collectors.toList());
    }

    public synchronized boolean open(SerialOpenRequest request) {
        close();

        currentPort = SerialPort.getCommPort(request.getPortName());
        currentPort.setComPortParameters(
                request.getBaudRate(),
                request.getDataBits(),
                request.getStopBits(),
                request.getParity()
        );
        currentPort.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, 1000, 1000);

        if (!currentPort.openPort()) {
            return false;
        }

        reading = true;
        Thread worker = new Thread(() -> readLoop(currentPort), "serial-reader");
        worker.setDaemon(true);
        worker.start();
        return true;
    }

    public synchronized void close() {
        reading = false;
        if (currentPort != null && currentPort.isOpen()) {
            currentPort.closePort();
        }
    }

    private void readLoop(SerialPort port) {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(port.getInputStream(), StandardCharsets.US_ASCII))) {
            String line;
            while (reading && (line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }

                FlightFrame frame = parser.parse(line, System.currentTimeMillis());
                if (frame != null) {
                    flightDataService.publishRealtime(frame);
                }
            }
        } catch (Exception ignored) {
        }
    }
}
