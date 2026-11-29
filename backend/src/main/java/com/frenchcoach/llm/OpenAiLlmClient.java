package com.frenchcoach.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.frenchcoach.common.LlmProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
public class OpenAiLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAiLlmClient.class);

    private final LlmProperties properties;
    private final RestClient client;

    public OpenAiLlmClient(LlmProperties properties, RestClient.Builder builder) {
        this.properties = properties;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        Duration timeout = Duration.ofSeconds(Math.max(5, properties.getTimeoutSeconds()));
        requestFactory.setConnectTimeout(Duration.ofSeconds(10));
        requestFactory.setReadTimeout(timeout);
        this.client = builder
                .baseUrl(properties.getBaseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public String complete(String systemPrompt, String userPrompt, boolean quality) {
        if (!properties.isConfigured()) {
            throw new LlmUnavailableException("No LLM API key configured (GEMINI_API_KEY)");
        }
        String model = quality ? properties.getModel().getQuality() : properties.getModel().getFast();
        Map<String, Object> body = Map.of(
                "model", model,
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
                    .header("Authorization", "Bearer " + properties.getApiKey())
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
            log.warn("LLM call failed ({}): {}", model, e.getMessage());
            throw new LlmUnavailableException("LLM call failed", e);
        }
    }
}
