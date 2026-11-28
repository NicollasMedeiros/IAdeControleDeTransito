package com.simulation;

public class TrafficLight {

    public enum State {
        GREEN,
        YELLOW,
        RED
    }

    private final Intersection.Direction direction;
    private State state;
    private int remainingTicks;
    private int yellowDurationTicks;

    public TrafficLight(Intersection.Direction direction) {
        this.direction = direction;
        this.state = State.RED;
        this.remainingTicks = 0;
        this.yellowDurationTicks = 25;
    }

    public void setState(State state, int durationTicks) {
        this.state = state;
        this.remainingTicks = Math.max(0, durationTicks);
    }

    public void tick() {
        if (remainingTicks > 0) {
            remainingTicks--;
        }
    }

    public boolean isExpired() {
        return remainingTicks <= 0;
    }

    public Intersection.Direction getDirection() {
        return direction;
    }

    public State getState() {
        return state;
    }

    public int getRemainingTicks() {
        return remainingTicks;
    }

    public int getYellowDurationTicks() {
        return yellowDurationTicks;
    }

    public void setYellowDurationTicks(int yellowDurationTicks) {
        this.yellowDurationTicks = Math.max(5, yellowDurationTicks);
    }

}