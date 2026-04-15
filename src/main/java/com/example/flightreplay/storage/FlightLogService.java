package com.example.flightreplay.storage;

import com.example.flightreplay.model.FlightFrame;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

@Service
public class FlightLogService {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Path baseDir = Paths.get("data");

    public FlightLogService() throws IOException {
        Files.createDirectories(baseDir.resolve("raw"));
        Files.createDirectories(baseDir.resolve("parsed"));
    }

    public void save(FlightFrame frame) {
        try {
            String day = LocalDate.now().toString();
            Path rawFile = baseDir.resolve("raw").resolve(day + ".log");
            Path parsedFile = baseDir.resolve("parsed").resolve(day + ".jsonl");

            Files.writeString(rawFile, frame.getRawSentence() + System.lineSeparator(),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            Files.writeString(parsedFile, objectMapper.writeValueAsString(frame) + System.lineSeparator(),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Exception ignored) {
        }
    }

    public List<FlightFrame> loadFrames(String date) {
        List<FlightFrame> result = new ArrayList<>();
        Path parsedFile = baseDir.resolve("parsed").resolve(date + ".jsonl");
        if (!Files.exists(parsedFile)) {
            return result;
        }

        try {
            for (String line : Files.readAllLines(parsedFile)) {
                if (!line.isBlank()) {
                    result.add(objectMapper.readValue(line, FlightFrame.class));
                }
            }
        } catch (Exception ignored) {
        }
        return result;
    }

    public List<String> listReplayDates() {
        Path parsedDir = baseDir.resolve("parsed");
        if (!Files.exists(parsedDir)) {
            return List.of();
        }

        try (Stream<Path> stream = Files.list(parsedDir)) {
            return stream
                    .filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(".jsonl"))
                    .map(name -> name.substring(0, name.length() - 6))
                    .sorted(Comparator.reverseOrder())
                    .toList();
        } catch (Exception ignored) {
            return List.of();
        }
    }
}
