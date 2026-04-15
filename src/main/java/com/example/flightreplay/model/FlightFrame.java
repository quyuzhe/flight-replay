package com.example.flightreplay.model;

public class FlightFrame {
    private String deviceId;
    private long timestamp;
    private String rawSentence;
    private boolean checksumValid;

    private Double heading;
    private Double roll;
    private Double pitch;

    private Double gyroX;
    private Double gyroY;
    private Double gyroZ;

    private Double accelX;
    private Double accelY;
    private Double accelZ;

    private Double latitude;
    private Double longitude;

    private Double altitude;
    private Double radarAltitude;

    private Double groundSpeed;
    private Double verticalSpeed;

    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public String getRawSentence() { return rawSentence; }
    public void setRawSentence(String rawSentence) { this.rawSentence = rawSentence; }

    public boolean isChecksumValid() { return checksumValid; }
    public void setChecksumValid(boolean checksumValid) { this.checksumValid = checksumValid; }

    public Double getHeading() { return heading; }
    public void setHeading(Double heading) { this.heading = heading; }

    public Double getRoll() { return roll; }
    public void setRoll(Double roll) { this.roll = roll; }

    public Double getPitch() { return pitch; }
    public void setPitch(Double pitch) { this.pitch = pitch; }

    public Double getGyroX() { return gyroX; }
    public void setGyroX(Double gyroX) { this.gyroX = gyroX; }

    public Double getGyroY() { return gyroY; }
    public void setGyroY(Double gyroY) { this.gyroY = gyroY; }

    public Double getGyroZ() { return gyroZ; }
    public void setGyroZ(Double gyroZ) { this.gyroZ = gyroZ; }

    public Double getAccelX() { return accelX; }
    public void setAccelX(Double accelX) { this.accelX = accelX; }

    public Double getAccelY() { return accelY; }
    public void setAccelY(Double accelY) { this.accelY = accelY; }

    public Double getAccelZ() { return accelZ; }
    public void setAccelZ(Double accelZ) { this.accelZ = accelZ; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public Double getAltitude() { return altitude; }
    public void setAltitude(Double altitude) { this.altitude = altitude; }

    public Double getRadarAltitude() { return radarAltitude; }
    public void setRadarAltitude(Double radarAltitude) { this.radarAltitude = radarAltitude; }

    public Double getGroundSpeed() { return groundSpeed; }
    public void setGroundSpeed(Double groundSpeed) { this.groundSpeed = groundSpeed; }

    public Double getVerticalSpeed() { return verticalSpeed; }
    public void setVerticalSpeed(Double verticalSpeed) { this.verticalSpeed = verticalSpeed; }
}
