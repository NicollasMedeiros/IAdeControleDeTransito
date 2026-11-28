package com.config;

import com.google.genai.Client;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class AiConfig {

    private static final String SYSTEM_PROMPT = """
            Você é o controlador de IA de um cruzamento com 4 semáforos (Norte, Sul, Leste, Oeste).
            Seu objetivo principal é evitar colisões e multas por avanço de sinal vermelho,
            mantendo o fluxo seguro e melhorando o tempo de reação/antecipação a cada erro.
            Sempre que houver batida ou multa, trate como falha crítica e antecipe mais as transições
            (amarelo e tempo de limpeza) para os próximos ciclos.
            Responda de forma objetiva e estritamente no formato pedido.
            """;

    @Bean
    public ChatClient trafficChatClient(
            @Value("${spring.ai.google.genai.api-key:}") String apiKey,
            @Value("${spring.ai.google.genai.chat.options.model:gemini-2.5-flash}") String modelName,
            @Value("${spring.ai.google.genai.chat.options.temperature:0.2}") Double temperature
    ) {
        ChatModel chatModel = buildChatModel(apiKey, modelName, temperature);
        return ChatClient.builder(chatModel)
                .defaultSystem(SYSTEM_PROMPT)
                .build();
    }

    private ChatModel buildChatModel(String apiKey, String modelName, Double temperature) {
        if (apiKey == null || apiKey.isBlank()) {
            return new FallbackChatModel();
        }

        Client genAiClient = Client.builder()
                .apiKey(apiKey.trim())
                .build();

        GoogleGenAiChatOptions options = GoogleGenAiChatOptions.builder()
                .model(modelName)
                .temperature(temperature)
                .build();

        return GoogleGenAiChatModel.builder()
                .genAiClient(genAiClient)
                .defaultOptions(options)
                .build();
    }

    private static class FallbackChatModel implements ChatModel {

        @Override
        public ChatResponse call(Prompt prompt) {
            AssistantMessage message = new AssistantMessage(
                    "GEMINI_API_KEY nao configurada. Mantendo parametros seguros padrao."
            );
            return new ChatResponse(List.of(new Generation(message)));
        }
    }

}