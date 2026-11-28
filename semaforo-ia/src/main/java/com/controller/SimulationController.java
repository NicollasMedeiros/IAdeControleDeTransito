package com.controller;

import com.agent.IncidentMemory;
import com.agent.TrafficAgentService;
import com.simulation.SimulationEngine;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/simulation")
@CrossOrigin("*")
public class SimulationController {

    private final SimulationEngine simulationEngine;
    private final TrafficAgentService trafficAgentService;
    private final IncidentMemory incidentMemory;

    public SimulationController(SimulationEngine simulationEngine,
                                TrafficAgentService trafficAgentService,
                                IncidentMemory incidentMemory) {
        this.simulationEngine = simulationEngine;
        this.trafficAgentService = trafficAgentService;
        this.incidentMemory = incidentMemory;
    }

    @GetMapping("/state")
    public ResponseEntity<Object> getState() {
        Map<String, Object> payload = new LinkedHashMap<>(simulationEngine.getSnapshot());
        payload.put("agent", trafficAgentService.getAgentStatus());
        payload.put("incidents", incidentMemory.toSnapshot());
        return ResponseEntity.ok(payload);
    }

    @PostMapping("/speed")
    public ResponseEntity<Object> setSpeed(@RequestParam int value) {
        if (value < 0 || value > 20) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "A velocidade deve estar entre 0 e 20."
            ));
        }
        simulationEngine.setSpeed(value);
        return getState();
    }

    @PostMapping("/reset")
    public ResponseEntity<Object> resetSimulation() {
        simulationEngine.reset();
        return getState();
    }

    @PostMapping("/evaluate-ai")
    public ResponseEntity<Object> forceAiEvaluation() {
        trafficAgentService.evaluateIfNeeded();
        return getState();
    }

}