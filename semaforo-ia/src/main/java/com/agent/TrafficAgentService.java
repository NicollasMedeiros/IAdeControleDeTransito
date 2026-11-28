package com.agent;

import com.simulation.SimulationEngine;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TrafficAgentService {

    private final ChatClient trafficChatClient;
    private final SimulationEngine simulationEngine;
    private final IncidentMemory incidentMemory;
    private final AtomicBoolean evaluating = new AtomicBoolean(false);

    private int lastAnalyzedCollisions = 0;
    private int lastAnalyzedViolations = 0;
    private long lastDecisionTick = 0;
    private String lastReasoning = "Aguardando primeira análise do cruzamento.";

    public TrafficAgentService(ChatClient trafficChatClient,
                               SimulationEngine simulationEngine,
                               IncidentMemory incidentMemory) {
        this.trafficChatClient = trafficChatClient;
        this.simulationEngine = simulationEngine;
        this.incidentMemory = incidentMemory;
    }

    @Async
    public void evaluateIfNeeded() {
        Map<String, Object> snap = simulationEngine.getSnapshot();
        int speed = ((Number) snap.get("speed")).intValue();
        if (speed == 0) {
            return;
        }

        long currentTick = ((Number) snap.get("ticks")).longValue();
        int collisions = ((Number) snap.get("collisions")).intValue();
        int violations = ((Number) snap.get("redLightViolations")).intValue();

        boolean hadNewIncident = collisions > lastAnalyzedCollisions || violations > lastAnalyzedViolations;
        boolean periodicCheck = (currentTick - lastDecisionTick) >= 250;

        if (!hadNewIncident && !periodicCheck) {
            return;
        }

        if (!evaluating.compareAndSet(false, true)) {
            return;
        }

        try {
            int currentGreen = ((Number) snap.get("greenDurationTicks")).intValue();
            int currentYellow = ((Number) snap.get("yellowDurationTicks")).intValue();
            int currentAllRed = ((Number) snap.get("allRedClearanceTicks")).intValue();
            String recentIncidentsSummary = incidentMemory.summarizeForAgent(8);

            String prompt = """
                    Analise o estado atual do cruzamento com 4 semáforos e o histórico recente de incidentes para ajustar os tempos em ticks.
                    Regras:
                    - Se houve novas colisões ou multas por sinal vermelho, aumente yellowDurationTicks e/ou allRedClearanceTicks para dar mais antecipação e limpeza do cruzamento.
                    - Se não houve incidentes recentes, você pode refinar levemente os tempos para manter fluidez sem perder segurança.
                    - Limites válidos: greenDurationTicks [40..200], yellowDurationTicks [15..65], allRedClearanceTicks [10..60].

                    Estado atual:
                    - tick: %d
                    - velocidadeSimulacao: %d
                    - faseAtual: %s
                    - colisoesTotais: %d (anterior: %d)
                    - multasSinalVermelhoTotais: %d (anterior: %d)
                    - greenDurationTicks: %d
                    - yellowDurationTicks: %d
                    - allRedClearanceTicks: %d

                    Incidentes recentes:
                    %s

                    Responda EXATAMENTE neste formato de 4 linhas:
                    GREEN: <numero>
                    YELLOW: <numero>
                    ALL_RED: <numero>
                    REASON: <explicacao curta em 1 frase>
                    """.formatted(
                    currentTick,
                    speed,
                    snap.get("phase"),
                    collisions,
                    lastAnalyzedCollisions,
                    violations,
                    lastAnalyzedViolations,
                    currentGreen,
                    currentYellow,
                    currentAllRed,
                    recentIncidentsSummary
            );

            String response = trafficChatClient.prompt()
                    .user(prompt)
                    .call()
                    .content();

            int newGreen = extractInt(response, "GREEN", currentGreen, 40, 200);
            int newYellow = extractInt(response, "YELLOW", currentYellow, 15, 65);
            int newAllRed = extractInt(response, "ALL_RED", currentAllRed, 10, 60);

            if (hadNewIncident) {
                newYellow = Math.max(newYellow, Math.min(65, currentYellow + 2));
                newAllRed = Math.max(newAllRed, Math.min(60, currentAllRed + 2));
            }

            simulationEngine.applyAiTuning(newGreen, newYellow, newAllRed);

            this.lastAnalyzedCollisions = collisions;
            this.lastAnalyzedViolations = violations;
            this.lastDecisionTick = currentTick;
            this.lastReasoning = extractReason(response,
                    hadNewIncident
                            ? "Incidente detectado: ampliada margem de amarelo e limpeza entre eixos."
                            : "Ajuste periódico aplicado para equilibrar segurança e fluxo.");
        } catch (Exception ex) {
            this.lastReasoning = "Fallback local ativo (IA indisponível no momento: " + ex.getMessage() + ")";
        } finally {
            evaluating.set(false);
        }
    }

    private int extractInt(String text, String key, int fallback, int min, int max) {
        if (text == null) {
            return fallback;
        }
        Matcher matcher = Pattern.compile("(?i)\\b" + Pattern.quote(key) + "\\s*[:=]\\s*(-?\\d+)").matcher(text);
        if (matcher.find()) {
            try {
                int val = Integer.parseInt(matcher.group(1));
                return Math.max(min, Math.min(max, val));
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    private String extractReason(String text, String fallback) {
        if (text == null) {
            return fallback;
        }
        Matcher matcher = Pattern.compile("(?i)\\bREASON\\s*[:=]\\s*(.+)").matcher(text);
        if (matcher.find()) {
            String reason = matcher.group(1).trim();
            if (!reason.isEmpty()) {
                return reason;
            }
        }
        return fallback;
    }

    public synchronized void resetMemory() {
        this.lastAnalyzedCollisions = 0;
        this.lastAnalyzedViolations = 0;
        this.lastDecisionTick = 0;
        this.lastReasoning = "Memória do agente reiniciada.";
    }

    public synchronized Map<String, Object> getAgentStatus() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("evaluating", evaluating.get());
        status.put("lastAnalyzedCollisions", lastAnalyzedCollisions);
        status.put("lastAnalyzedViolations", lastAnalyzedViolations);
        status.put("lastDecisionTick", lastDecisionTick);
        status.put("lastReasoning", lastReasoning);
        return status;
    }

}