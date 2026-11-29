package com.frenchcoach.llm;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.frenchcoach.common.LlmProperties;
import com.frenchcoach.common.TextUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class LlmJsonService {

    private static final Logger log = LoggerFactory.getLogger(LlmJsonService.class);

    private final LlmClient client;
    private final LlmProperties properties;
    private final ObjectMapper mapper;

    public LlmJsonService(LlmClient client, LlmProperties properties, ObjectMapper mapper) {
        this.client = client;
        this.properties = properties;
        this.mapper = mapper;
    }

    public boolean isAvailable() {
        return properties.isConfigured();
    }

    public <T> Optional<T> complete(String systemPrompt, String userPrompt, Class<T> type, boolean quality) {
        if (!isAvailable()) {
            return Optional.empty();
        }
        try {
            String raw = client.complete(systemPrompt, userPrompt, quality);
            String json = TextUtil.extractJson(raw);
            return Optional.ofNullable(mapper.readValue(json, type));
        } catch (Exception e) {
            log.warn("Falling back to local content: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
