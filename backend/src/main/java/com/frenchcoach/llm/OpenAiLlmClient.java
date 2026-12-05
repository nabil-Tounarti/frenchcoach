package com.frenchcoach.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.frenchcoach.common.LlmProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Calls one OpenAI-compatible provider (Gemini, Groq, ...).
 * Instances are built and orchestrated by {@link FailoverLlmClient}.
 */
public class OpenAiLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAiLlmClient.class);

    private final String name;
    private final String apiKey;
    private final LlmProperties.Model model;
    private final RestClient client;

    public OpenAiLlmClient(String name,
                           String baseUrl,
                           String apiKey,
                           LlmProperties.Model model,
                           int timeoutSeconds,
                           RestClient.Builder builder) {
        this.name = name;
        this.apiKey = apiKey;
        this.model = model;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        Duration timeout = Duration.ofSeconds(Math.max(5, timeoutSeconds));
        requestFactory.setConnectTimeout(Duration.ofSeconds(10));
        requestFactory.setReadTimeout(timeout);
        this.client = builder
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public String name() {
        return name;
    }

    @Override
    public String complete(String systemPrompt, String userPrompt, boolean quality) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new LlmUnavailableException("No API key configured for provider " + name);
        }
        String modelName = quality ? model.getQuality() : model.getFast();
        Map<String, Object> body = Map.of(
                "model", modelName,
                "temperature", quality ? 0.65 : 0.45,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)
                )
        );
        try {
            JsonNode response = client.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + apiKey)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
            if (response == null) {
                throw new LlmUnavailableException("Empty LLM response");
            }
            JsonNode content = response.path("choices").path(0).path("message").path("content");
            if (content.isMissingNode() || content.asText().isBlank()) {
                throw new LlmUnavailableException("LLM response has no content");
            }
            return content.asText();
        } catch (LlmUnavailableException e) {
            throw e;
        } catch (Exception e) {
            log.warn("LLM call failed (provider={}, model={}): {}", name, modelName, e.getMessage());
            throw new LlmUnavailableException(
                    "LLM call failed (" + name + "/" + modelName + "): " + e.getMessage(), e);
        }
    }
}
