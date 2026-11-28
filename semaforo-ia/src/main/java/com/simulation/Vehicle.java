package com.simulation;

public class Vehicle {

    private final String id;
    private final Intersection.Direction origin;
    private double x;
    private double y;
    private double speed;
    private final double size;
    private boolean redLightViolationRecorded;

    public Vehicle(String id, Intersection.Direction origin, double x, double y, double speed, double size) {
        this.id = id;
        this.origin = origin;
        this.x = x;
        this.y = y;
        this.speed = speed;
        this.size = size;
        this.redLightViolationRecorded = false;
    }

    public void move(double delta) {
        double stepDistance = this.speed * delta;
        switch (origin) {
            case NORTH -> this.y += stepDistance; // vem de cima para baixo
            case SOUTH -> this.y -= stepDistance; // vem de baixo para cima
            case WEST -> this.x += stepDistance;  // vem da esquerda para a direita
            case EAST -> this.x -= stepDistance;  // vem da direita para a esquerda
        }
    }

    public String getId() {
        return id;
    }

    public Intersection.Direction getOrigin() {
        return origin;
    }

    public double getX() {
        return x;
    }

    public void setX(double x) {
        this.x = x;
    }

    public double getY() {
        return y;
    }

    public void setY(double y) {
        this.y = y;
    }

    public double getSpeed() {
        return speed;
    }

    public void setSpeed(double speed) {
        this.speed = Math.max(0.0, speed);
    }

    public double getSize() {
        return size;
    }

    public boolean isRedLightViolationRecorded() {
        return redLightViolationRecorded;
    }

    public void markRedLightViolationRecorded() {
        this.redLightViolationRecorded = true;
    }

}