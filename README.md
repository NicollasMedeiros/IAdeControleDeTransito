# Simulador de Cruzamento 4 Vias com Spring AI

Simulação em tempo real de um cruzamento com 4 semáforos (**Norte, Sul, Leste e Oeste**) controlada com apoio de um agente de IA usando **Java 21**, **Spring Boot 3.4.3** e **Spring AI** integrado ao **Google Gemini** via API do Google AI Studio (sem dependência do Vertex AI).

## Funcionalidades

* **Simulação em tempo real (`0x` a `20x`):** controle de velocidade da simulação, pausa, retomada e reset diretamente pela interface web (`localhost:8080`).
* **Agente de IA para ajuste de tempos semafóricos:** analisa o estado do cruzamento (tick atual, velocidade, fase, colisões e infrações de sinal vermelho) e o histórico recente de incidentes para ajustar `greenDurationTicks`, `yellowDurationTicks` e `allRedClearanceTicks` dentro de limites seguros.
* **Resiliência e fallback:** funciona mesmo sem chave de API configurada (utilizando fallback seguro) e trata falhas na chamada ao modelo sem derrubar a simulação.
* **Painel visual interativo:** renderização do cruzamento em `<canvas>` acompanhada de métricas de colisões, multas por sinal vermelho, tempos configurados, decisão mais recente da IA e registro de incidentes.

## Arquitetura do Projeto

O projeto é organizado em camadas e pacotes específicos:

```text
src/main/java
├── com/semaforo/ia/         # Classe principal (SemaforoAiApplication) com @ComponentScan, @EnableScheduling e @EnableAsync
├── com/config/              # Configuração do ChatClient e GoogleGenAiChatModel (AiConfig)
├── com/agent/               # Orquestração da IA e memória de incidentes (TrafficAgentService, IncidentMemory)
├── com/simulation/          # Motor da simulação e regras de tráfego (SimulationEngine)
└── com/controller/          # Endpoints REST da simulação e do agente (SimulationController)
```

## Pré-requisitos

* **JDK 21** (ou superior compatível com o projeto)
* **Maven 3.9+** (ou wrapper `mvnw` / `mvnw.cmd`)
* Uma chave de API do **Google AI Studio** (`GEMINI_API_KEY`) caso queira utilizar o modelo Gemini real

## Como Executar

### 1. Configure a variável de ambiente (opcional para rodar sem IA)

Defina `GEMINI_API_KEY` com a sua chave do Google AI Studio:

* **Windows (PowerShell):**
  ```powershell
  $env:GEMINI_API_KEY="sua_chave_aqui"
  ```
* **Linux / macOS:**
  ```bash
  export GEMINI_API_KEY="sua_chave_aqui"
  ```
* **IntelliJ IDEA:** abra **Run -> Edit Configurations...**, selecione a configuração da aplicação e adicione `GEMINI_API_KEY=sua_chave_aqui` em **Environment variables**.

### 2. Suba a aplicação

No terminal, na raiz do projeto:

```bash
mvn spring-boot:run
```

Ou execute diretamente a classe `SemaforoAiApplication` pelo IntelliJ IDEA.

### 3. Acesse a interface

Abra o navegador em:

```text
http://localhost:8080
```

## Configuração (`src/main/resources/application.yml`)

A aplicação é configurada para utilizar a API do Gemini via `GEMINI_API_KEY` sem exigir `project-id` ou credenciais do Vertex AI:

```yaml
server:
  port: 8080

spring:
  application:
    name: semaforo-ia

  autoconfigure:
    exclude:
      - org.springframework.ai.model.google.genai.autoconfigure.chat.GoogleGenAiChatAutoConfiguration

  ai:
    google:
      genai:
        api-key: ${GEMINI_API_KEY:}
        chat:
          options:
            model: gemini-2.5-flash
            temperature: 0.2
```

## Segurança e Versionamento

* Nunca faça commit da sua `GEMINI_API_KEY` real no código ou em arquivos versionados.
* Mantenha `target/`, `.idea/`, `*.iml` e `.env` ignorados no `.gitignore`.
