package com.example.flightreplay.parser;

import com.example.flightreplay.model.FlightFrame;
import org.springframework.stereotype.Component;

@Component
public class C22SentenceParser {

    public FlightFrame parse(String sentence, long receiveTime) {
        if (sentence == null || !sentence.startsWith("$") || !sentence.contains("*")) {
            return null;
        }

        int star = sentence.lastIndexOf('*');
        String body = sentence.substring(1, star);
        String checksumText = sentence.substring(star + 1).trim();

        FlightFrame frame = new FlightFrame();
        frame.setTimestamp(receiveTime);
        frame.setRawSentence(sentence);
        frame.setChecksumValid(verifyChecksum(body, checksumText));

        String[] parts = body.split(",");
        if (parts.length < 16) {
            return frame;
        }

        frame.setDeviceId(parts[0]);
        frame.setHeading(parseDouble(parts, 1));
        frame.setRoll(parseDouble(parts, 2));
        frame.setPitch(parseDouble(parts, 3));
        frame.setGyroX(parseDouble(parts, 4));
        frame.setGyroY(parseDouble(parts, 5));
        frame.setGyroZ(parseDouble(parts, 6));
        frame.setAccelX(parseDouble(parts, 7));
        frame.setAccelY(parseDouble(parts, 8));
        frame.setAccelZ(parseDouble(parts, 9));
        frame.setLatitude(parseDouble(parts, 10));
        frame.setLongitude(parseDouble(parts, 11));
        frame.setAltitude(parseDouble(parts, 12));
        frame.setRadarAltitude(parseRadarAltitude(parts, 13));
        frame.setGroundSpeed(parseDouble(parts, 14));
        frame.setVerticalSpeed(parseDouble(parts, 15));

        return frame;
    }

    private boolean verifyChecksum(String body, String checksumText) {
        int checksum = 0;
        for (char c : body.toCharArray()) {
            checksum ^= c;
        }
        String actual = String.format("%02X", checksum);
        return actual.equalsIgnoreCase(checksumText);
    }

    private Double parseDouble(String[] parts, int index) {
        if (index >= parts.length || parts[index] == null || parts[index].isBlank()) {
            return null;
        }
        try {
            return Double.parseDouble(parts[index]);
        } catch (Exception e) {
            return null;
        }
    }

    private Double parseRadarAltitude(String[] parts, int index) {
        if (index >= parts.length || parts[index] == null || parts[index].isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(parts[index]) * 0.001d;
        } catch (Exception e) {
            return parseDouble(parts, index);
        }
    }
}
