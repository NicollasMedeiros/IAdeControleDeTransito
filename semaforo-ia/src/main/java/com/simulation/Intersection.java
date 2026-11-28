package com.simulation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Intersection {

    public enum Direction {
        NORTH,
        SOUTH,
        EAST,
        WEST
    }

    private final Map<Direction, TrafficLight> trafficLights = new EnumMap<>(Direction.class);
    private final List<Vehicle> vehicles = new ArrayList<>();

    // Limites da caixa central do cruzamento (em unidades do mundo/canvas)
    private final double minX;
    private final double maxX;
    private final double minY;
    private final double maxY;

    public Intersection(double minX, double maxX, double minY, double maxY) {
        this.minX = minX;
        this.maxX = maxX;
        this.minY = minY;
        this.maxY = maxY;

        for (Direction direction : Direction.values()) {
            trafficLights.put(direction, new TrafficLight(direction));
        }
    }

    public TrafficLight getTrafficLight(Direction direction) {
        return trafficLights.get(direction);
    }

    public Map<Direction, TrafficLight> getTrafficLights() {
        return Collections.unmodifiableMap(trafficLights);
    }

    public List<Vehicle> getVehicles() {
        return Collections.unmodifiableList(vehicles);
    }

    public void addVehicle(Vehicle vehicle) {
        if (vehicle != null) {
            vehicles.add(vehicle);
        }
    }

    public void clearVehicles() {
        vehicles.clear();
    }

    public boolean isInsideBox(double x, double y) {
        return x >= minX && x <= maxX && y >= minY && y <= maxY;
    }

    public boolean hasCollision() {
        int count = vehicles.size();
        for (int i = 0; i < count; i++) {
            Vehicle a = vehicles.get(i);
            if (!isInsideBox(a.getX(), a.getY())) {
                continue;
            }
            for (int j = i + 1; j < count; j++) {
                Vehicle b = vehicles.get(j);
                if (!isInsideBox(b.getX(), b.getY())) {
                    continue;
                }
                double dx = a.getX() - b.getX();
                double dy = a.getY() - b.getY();
                double minDistance = (a.getSize() + b.getSize()) * 0.75;
                if ((dx * dx + dy * dy) < (minDistance * minDistance)) {
                    return true;
                }
            }
        }
        return false;
    }

    public Map<String, Object> toSnapshot() {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("trafficLights", trafficLights);
        snapshot.put("vehicles", vehicles);
        snapshot.put("vehicleCount", vehicles.size());
        return snapshot;
    }

    public double getMinX() {
        return minX;
    }

    public double getMaxX() {
        return maxX;
    }

    public double getMinY() {
        return minY;
    }

    public double getMaxY() {
        return maxY;
    }

}