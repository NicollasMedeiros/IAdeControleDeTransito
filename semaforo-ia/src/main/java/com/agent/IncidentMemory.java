package com.agent;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class IncidentMemory {

    public enum IncidentType {
        COLLISION,
        RED_LIGHT_VIOLATION
    }

    public static class IncidentRecord {
        private final IncidentType type;
        private final long tick;
        private final String phase;
        private final String details;
        private final Instant timestamp;

        public IncidentRecord(IncidentType type, long tick, String phase, String details) {
            this.type = type;
            this.tick = tick;
            this.phase = phase;
            this.details = details;
            this.timestamp = Instant.now();
        }

        public IncidentType getType() {
            return type;
        }

        public long getTick() {
            return tick;
        }

        public String getPhase() {
            return phase;
        }

        public String getDetails() {
            return details;
        }

        public Instant getTimestamp() {
            return timestamp;
        }
    }

    private static final int MAX_RECORDS = 50;
    private final Deque<IncidentRecord> records = new ArrayDeque<>();

    public synchronized void recordIncident(IncidentType type, long tick, String phase, String details) {
        if (records.size() >= MAX_RECORDS) {
            records.removeFirst();
        }
        records.addLast(new IncidentRecord(type, tick, phase, details));
    }

    public synchronized List<IncidentRecord> getRecentIncidents(int limit) {
        List<IncidentRecord> all = new ArrayList<>(records);
        Collections.reverse(all); // mais recentes primeiro
        if (limit <= 0 || limit >= all.size()) {
            return all;
        }
        return all.subList(0, limit);
    }

    public synchronized String summarizeForAgent(int limit) {
        List<IncidentRecord> recent = getRecentIncidents(limit);
        if (recent.isEmpty()) {
            return "Nenhum incidente registrado até o momento.";
        }
        StringBuilder sb = new StringBuilder();
        for (IncidentRecord r : recent) {
            sb.append("- [tick=")
                    .append(r.getTick())
                    .append(", fase=")
                    .append(r.getPhase())
                    .append(", tipo=")
                    .append(r.getType())
                    .append("] ")
                    .append(r.getDetails())
                    .append("\n");
        }
        return sb.toString().trim();
    }

    public synchronized void clear() {
        records.clear();
    }

    public synchronized Map<String, Object> toSnapshot() {
        Map<String, Object> snap = new LinkedHashMap<>();
        snap.put("totalStored", records.size());
        snap.put("recent", getRecentIncidents(15));
        return snap;
    }

}