package com.example.flightreplay.service;

import com.example.flightreplay.model.FlightFrame;
import com.example.flightreplay.storage.FlightLogService;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class ReplayService {

    private final FlightLogService flightLogService;
    private final FlightDataService flightDataService;
    private final AtomicBoolean replaying = new AtomicBoolean(false);
    private final AtomicBoolean paused = new AtomicBoolean(false);
    private volatile Thread currentWorker;
    private volatile String currentDate;
    private volatile double currentSpeed = 1.0d;
    private volatile int totalFrames;
    private volatile int currentIndex;

    public ReplayService(FlightLogService flightLogService, FlightDataService flightDataService) {
        this.flightLogService = flightLogService;
        this.flightDataService = flightDataService;
    }

    public synchronized int replay(String date, double speed) {
        stop();

        List<FlightFrame> frames = flightLogService.loadFrames(date);
        currentDate = date;
        currentSpeed = Math.max(speed, 0.1d);
        totalFrames = frames.size();
        currentIndex = 0;
        paused.set(false);

        if (frames.isEmpty()) {
            replaying.set(false);
            publishStatus("idle");
            return 0;
        }

        if (frames.size() < 2) {
            replaying.set(true);
            publishStatus("running");
            frames.forEach(frame -> {
                currentIndex++;
                flightDataService.publishReplay(frame);
                publishStatus("running");
            });
            replaying.set(false);
            publishStatus("completed");
            return frames.size();
        }

        replaying.set(true);
        publishStatus("running");
        Thread worker = new Thread(() -> {
            try {
                for (int i = 0; i < frames.size() && replaying.get(); i++) {
                    waitIfPaused();
                    if (!replaying.get()) {
                        break;
                    }

                    FlightFrame current = frames.get(i);
                    currentIndex = i + 1;
                    flightDataService.publishReplay(current);
                    publishStatus("running");

                    if (i < frames.size() - 1) {
                        long diff = frames.get(i + 1).getTimestamp() - current.getTimestamp();
                        long sleep = Math.max(10L, (long) (diff / currentSpeed));
                        sleepInterruptibly(sleep);
                    }
                }
            } finally {
                boolean completed = replaying.get() && currentIndex >= totalFrames;
                replaying.set(false);
                paused.set(false);
                currentWorker = null;
                publishStatus(completed ? "completed" : "idle");
            }
        }, "flight-replay-worker");
        worker.setDaemon(true);
        currentWorker = worker;
        worker.start();
        return frames.size();
    }

    public synchronized void stop() {
        replaying.set(false);
        paused.set(false);
        if (currentWorker != null) {
            currentWorker.interrupt();
            currentWorker = null;
        }
        publishStatus("idle");
    }

    public synchronized Map<String, Object> pause() {
        if (replaying.get()) {
            paused.set(true);
            publishStatus("paused");
        }
        return snapshot();
    }

    public synchronized Map<String, Object> resume() {
        if (replaying.get() && paused.get()) {
            paused.set(false);
            notifyWorker();
            publishStatus("running");
        }
        return snapshot();
    }

    public Map<String, Object> snapshot() {
        String status = replaying.get() ? (paused.get() ? "paused" : "running") : "idle";
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", status);
        result.put("replaying", replaying.get());
        result.put("paused", paused.get());
        result.put("date", currentDate);
        result.put("speed", currentSpeed);
        result.put("currentIndex", currentIndex);
        result.put("totalFrames", totalFrames);
        result.put("progress", totalFrames > 0 ? (double) currentIndex / totalFrames : 0d);
        return result;
    }

    public boolean isReplaying() {
        return replaying.get();
    }

    private void waitIfPaused() {
        synchronized (this) {
            while (replaying.get() && paused.get()) {
                try {
                    this.wait(200L);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    private void sleepInterruptibly(long millis) {
        long remaining = millis;
        long step = 200L;
        while (replaying.get() && remaining > 0) {
            waitIfPaused();
            if (!replaying.get()) {
                return;
            }
            long currentSleep = Math.min(step, remaining);
            try {
                Thread.sleep(currentSleep);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            remaining -= currentSleep;
        }
    }

    private synchronized void notifyWorker() {
        this.notifyAll();
    }

    private void publishStatus(String status) {
        Map<String, Object> payload = snapshot();
        payload.put("status", status);
        flightDataService.publishReplayStatus(payload);
    }
}
