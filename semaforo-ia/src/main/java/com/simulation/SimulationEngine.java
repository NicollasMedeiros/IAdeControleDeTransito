package com.simulation;

import com.agent.IncidentMemory;
import com.agent.TrafficAgentService;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class SimulationEngine {

    private enum Phase {
        NS_GREEN,
        NS_YELLOW,
        ALL_RED_TO_EW,
        EW_GREEN,
        EW_YELLOW,
        ALL_RED_TO_NS
    }

    // Mundo 800x800, cruzamento central de 320 a 480
    private final Intersection intersection = new Intersection(320, 480, 320, 480);
    private final Random random = new Random();
    private final AtomicLong vehicleIdSeq = new AtomicLong(1);
    private final TrafficAgentService trafficAgentService;
    private final IncidentMemory incidentMemory;

    private int speed = 1; // 0 = pausado, 1..20 = multiplicador
    private long tickCount = 0;
    private int collisions = 0;
    private int redLightViolations = 0;

    // Parâmetros ajustáveis pela IA (Gemini)
    private int greenDurationTicks = 90;
    private int yellowDurationTicks = 25;
    private int allRedClearanceTicks = 15; // margem de limpeza entre eixos

    private Phase currentPhase = Phase.NS_GREEN;
    private int phaseTicksRemaining = greenDurationTicks;

    public SimulationEngine(@Lazy TrafficAgentService trafficAgentService, IncidentMemory incidentMemory) {
        this.trafficAgentService = trafficAgentService;
        this.incidentMemory = incidentMemory;
        applyPhaseToLights();
    }

    @Scheduled(fixedRate = 50)
    public synchronized void scheduledLoop() {
        step();
    }

    public synchronized void step() {
        if (speed == 0) {
            return;
        }
        for (int i = 0; i < speed; i++) {
            tickOnce();
        }
        trafficAgentService.evaluateIfNeeded();
    }

    private void tickOnce() {
        tickCount++;

        // 1. Atualiza o ciclo dos 4 semáforos
        updateTrafficLights();

        // 2. Gera novos carros periodicamente
        if (tickCount % 35 == 0 && intersection.getVehicles().size() < 28) {
            spawnRandomVehicle();
        }

        // 3. Move veículos, verifica sinal vermelho e limpa quem já saiu da tela
        updateVehicles();

        // 4. Verifica colisões dentro do cruzamento
        checkCollisions();
    }

    private void updateTrafficLights() {
        phaseTicksRemaining--;
        for (TrafficLight light : intersection.getTrafficLights().values()) {
            light.tick();
        }

        if (phaseTicksRemaining <= 0) {
            switch (currentPhase) {
                case NS_GREEN -> {
                    currentPhase = Phase.NS_YELLOW;
                    phaseTicksRemaining = yellowDurationTicks;
                }
                case NS_YELLOW -> {
                    currentPhase = Phase.ALL_RED_TO_EW;
                    phaseTicksRemaining = allRedClearanceTicks;
                }
                case ALL_RED_TO_EW -> {
                    currentPhase = Phase.EW_GREEN;
                    phaseTicksRemaining = greenDurationTicks;
                }
                case EW_GREEN -> {
                    currentPhase = Phase.EW_YELLOW;
                    phaseTicksRemaining = yellowDurationTicks;
                }
                case EW_YELLOW -> {
                    currentPhase = Phase.ALL_RED_TO_NS;
                    phaseTicksRemaining = allRedClearanceTicks;
                }
                case ALL_RED_TO_NS -> {
                    currentPhase = Phase.NS_GREEN;
                    phaseTicksRemaining = greenDurationTicks;
                }
            }
            applyPhaseToLights();
        }
    }

    private void applyPhaseToLights() {
        TrafficLight north = intersection.getTrafficLight(Intersection.Direction.NORTH);
        TrafficLight south = intersection.getTrafficLight(Intersection.Direction.SOUTH);
        TrafficLight east = intersection.getTrafficLight(Intersection.Direction.EAST);
        TrafficLight west = intersection.getTrafficLight(Intersection.Direction.WEST);

        switch (currentPhase) {
            case NS_GREEN -> {
                north.setState(TrafficLight.State.GREEN, phaseTicksRemaining);
                south.setState(TrafficLight.State.GREEN, phaseTicksRemaining);
                east.setState(TrafficLight.State.RED, phaseTicksRemaining);
                west.setState(TrafficLight.State.RED, phaseTicksRemaining);
            }
            case NS_YELLOW -> {
                north.setState(TrafficLight.State.YELLOW, phaseTicksRemaining);
                south.setState(TrafficLight.State.YELLOW, phaseTicksRemaining);
                east.setState(TrafficLight.State.RED, phaseTicksRemaining);
                west.setState(TrafficLight.State.RED, phaseTicksRemaining);
            }
            case ALL_RED_TO_EW, ALL_RED_TO_NS -> {
                north.setState(TrafficLight.State.RED, phaseTicksRemaining);
                south.setState(TrafficLight.State.RED, phaseTicksRemaining);
                east.setState(TrafficLight.State.RED, phaseTicksRemaining);
                west.setState(TrafficLight.State.RED, phaseTicksRemaining);
            }
            case EW_GREEN -> {
                north.setState(TrafficLight.State.RED, phaseTicksRemaining);
                south.setState(TrafficLight.State.RED, phaseTicksRemaining);
                east.setState(TrafficLight.State.GREEN, phaseTicksRemaining);
                west.setState(TrafficLight.State.GREEN, phaseTicksRemaining);
            }
            case EW_YELLOW -> {
                north.setState(TrafficLight.State.RED, phaseTicksRemaining);
                south.setState(TrafficLight.State.RED, phaseTicksRemaining);
                east.setState(TrafficLight.State.YELLOW, phaseTicksRemaining);
                west.setState(TrafficLight.State.YELLOW, phaseTicksRemaining);
            }
        }
    }

    private void spawnRandomVehicle() {
        Intersection.Direction[] dirs = Intersection.Direction.values();
        Intersection.Direction dir = dirs[random.nextInt(dirs.length)];

        // Mão direita no canvas 800x800
        double x = switch (dir) {
            case NORTH -> 365; // desce pela faixa esquerda
            case SOUTH -> 435; // sobe pela faixa direita
            case WEST -> -20;  // vai para direita na faixa inferior
            case EAST -> 820;  // vai para esquerda na faixa superior
        };
        double y = switch (dir) {
            case NORTH -> -20;
            case SOUTH -> 820;
            case WEST -> 435;
            case EAST -> 365;
        };

        // Evita spawnar em cima de outro carro na entrada
        for (Vehicle existing : intersection.getVehicles()) {
            if (existing.getOrigin() == dir && Math.hypot(existing.getX() - x, existing.getY() - y) < 55) {
                return;
            }
        }

        double baseSpeed = 2.6 + random.nextDouble() * 0.9;
        Vehicle v = new Vehicle("V-" + vehicleIdSeq.getAndIncrement(), dir, x, y, baseSpeed, 22);
        intersection.addVehicle(v);
    }

    private void updateVehicles() {
        List<Vehicle> snapshot = new ArrayList<>(intersection.getVehicles());
        List<Vehicle> toKeep = new ArrayList<>();

        for (Vehicle v : snapshot) {
            TrafficLight light = intersection.getTrafficLight(v.getOrigin());
            boolean shouldStop = shouldStopAtLine(v, light) || hasVehicleAhead(v, snapshot);

            if (!shouldStop) {
                v.move(1.0);
            }

            // Detecta avanço de sinal vermelho ao cruzar a linha de retenção
            if (!v.isRedLightViolationRecorded()
                    && light.getState() == TrafficLight.State.RED
                    && intersection.isInsideBox(v.getX(), v.getY())) {
                v.markRedLightViolationRecorded();
                recordRedLightViolation(v);
            }

            // Mantém apenas carros que ainda estão dentro da área visível (-60..860)
            if (v.getX() >= -60 && v.getX() <= 860 && v.getY() >= -60 && v.getY() <= 860) {
                toKeep.add(v);
            }
        }

        intersection.clearVehicles();
        for (Vehicle v : toKeep) {
            intersection.addVehicle(v);
        }
    }

    private boolean shouldStopAtLine(Vehicle v, TrafficLight light) {
        if (light.getState() == TrafficLight.State.GREEN) {
            return false;
        }
        // Pequena chance de motorista imprudente/atrasado tentar passar no amarelo curto
        if (light.getState() == TrafficLight.State.YELLOW && random.nextDouble() < 0.12) {
            return false;
        }

        return switch (v.getOrigin()) {
            case NORTH -> v.getY() >= 285 && v.getY() <= 312;
            case SOUTH -> v.getY() <= 515 && v.getY() >= 488;
            case WEST -> v.getX() >= 285 && v.getX() <= 312;
            case EAST -> v.getX() <= 515 && v.getX() >= 488;
        };
    }

    private boolean hasVehicleAhead(Vehicle current, List<Vehicle> all) {
        for (Vehicle other : all) {
            if (other == current || other.getOrigin() != current.getOrigin()) {
                continue;
            }
            double dist = switch (current.getOrigin()) {
                case NORTH -> other.getY() - current.getY();
                case SOUTH -> current.getY() - other.getY();
                case WEST -> other.getX() - current.getX();
                case EAST -> current.getX() - other.getX();
            };
            if (dist > 0 && dist < 42) {
                return true;
            }
        }
        return false;
    }

    private void checkCollisions() {
        if (intersection.hasCollision()) {
            recordCollision();
            // Remove veículos dentro da caixa central para destravar o cruzamento após a batida
            List<Vehicle> survivors = new ArrayList<>();
            for (Vehicle v : intersection.getVehicles()) {
                if (!intersection.isInsideBox(v.getX(), v.getY())) {
                    survivors.add(v);
                }
            }
            intersection.clearVehicles();
            for (Vehicle v : survivors) {
                intersection.addVehicle(v);
            }
        }
    }

    public void recordCollision() {
        this.collisions++;
        // Aumenta tempo de amarelo e limpeza entre fases como resposta imediata
        this.yellowDurationTicks = Math.min(60, this.yellowDurationTicks + 4);
        this.allRedClearanceTicks = Math.min(50, this.allRedClearanceTicks + 5);
        incidentMemory.recordIncident(
                IncidentMemory.IncidentType.COLLISION,
                this.tickCount,
                this.currentPhase.name(),
                "Colisão dentro do cruzamento (yellow=" + yellowDurationTicks + ", allRed=" + allRedClearanceTicks + ")"
        );
    }

    public void recordRedLightViolation(Vehicle vehicle) {
        this.redLightViolations++;
        this.yellowDurationTicks = Math.min(60, this.yellowDurationTicks + 2);
        incidentMemory.recordIncident(
                IncidentMemory.IncidentType.RED_LIGHT_VIOLATION,
                this.tickCount,
                this.currentPhase.name(),
                "Veículo " + vehicle.getId() + " (" + vehicle.getOrigin() + ") avançou o sinal vermelho"
        );
    }

    public synchronized void applyAiTuning(int newGreenTicks, int newYellowTicks, int newAllRedTicks) {
        this.greenDurationTicks = Math.max(40, Math.min(200, newGreenTicks));
        this.yellowDurationTicks = Math.max(15, Math.min(65, newYellowTicks));
        this.allRedClearanceTicks = Math.max(10, Math.min(60, newAllRedTicks));
    }

    public synchronized void reset() {
        this.speed = 1;
        this.tickCount = 0;
        this.collisions = 0;
        this.redLightViolations = 0;
        this.greenDurationTicks = 90;
        this.yellowDurationTicks = 25;
        this.allRedClearanceTicks = 15;
        this.currentPhase = Phase.NS_GREEN;
        this.phaseTicksRemaining = this.greenDurationTicks;
        this.intersection.clearVehicles();
        applyPhaseToLights();
        incidentMemory.clear();
        trafficAgentService.resetMemory();
    }

    public synchronized Map<String, Object> getSnapshot() {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("speed", speed);
        snapshot.put("status", speed == 0 ? "PAUSED" : "RUNNING");
        snapshot.put("ticks", tickCount);
        snapshot.put("phase", currentPhase.name());
        snapshot.put("collisions", collisions);
        snapshot.put("redLightViolations", redLightViolations);
        snapshot.put("greenDurationTicks", greenDurationTicks);
        snapshot.put("yellowDurationTicks", yellowDurationTicks);
        snapshot.put("allRedClearanceTicks", allRedClearanceTicks);
        snapshot.put("intersection", intersection.toSnapshot());
        return snapshot;
    }

    public synchronized int getSpeed() {
        return speed;
    }

    public synchronized void setSpeed(int speed) {
        if (speed < 0 || speed > 20) {
            throw new IllegalArgumentException("A velocidade deve estar entre 0 e 20.");
        }
        this.speed = speed;
    }

    public synchronized int getCollisions() {
        return collisions;
    }

    public synchronized int getRedLightViolations() {
        return redLightViolations;
    }

    public synchronized int getGreenDurationTicks() {
        return greenDurationTicks;
    }

    public synchronized int getYellowDurationTicks() {
        return yellowDurationTicks;
    }

    public synchronized int getAllRedClearanceTicks() {
        return allRedClearanceTicks;
    }

}