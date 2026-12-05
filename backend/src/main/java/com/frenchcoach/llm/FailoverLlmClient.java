package com.frenchcoach.llm;

import com.frenchcoach.common.LlmProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Spreads LLM calls across all configured providers (round-robin) and fails
 * over to the next provider when one is unavailable: rate limit (429), quota,
 * timeout, bad model, ...
 *
 * With two providers, call 1 goes to the first provider, call 2 to the second,
 * call 3 to the first again, and so on. Each call gets at most one attempt per
 * provider; if every provider fails, the last error is propagated.
 */
@Component
public class FailoverLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(FailoverLlmClient.class);

    private final List<NamedClient> clients;
    private final AtomicInteger next = new AtomicInteger();

    @Autowired
    public FailoverLlmClient(LlmProperties properties, RestClient.Builder builder) {
        this(properties.resolvedProviders().stream()
                .map(provider -> new NamedClient(
                        provider.getName(),
                        new OpenAiLlmClient(
                                provider.getName(),
                                provider.getBaseUrl(),
                                provider.getApiKey(),
                                provider.getModel(),
                                properties.getTimeoutSeconds(),
                                builder)))
                .toList());
        log.info("LLM providers enabled (round-robin + failover): {}",
                clients.stream().map(NamedClient::name).toList());
    }

    FailoverLlmClient(List<NamedClient> clients) {
        this.clients = List.copyOf(clients);
    }

    @Override
    public String complete(String systemPrompt, String userPrompt, boolean quality) {
        if (clients.isEmpty()) {
            throw new LlmUnavailableException("No LLM provider configured (GEMINI_API_KEY / GROQ_API_KEY)");
        }
        int start = Math.floorMod(next.getAndIncrement(), clients.size());
        LlmUnavailableException last = null;
        for (int i = 0; i < clients.size(); i++) {
            NamedClient client = clients.get((start + i) % clients.size());
            try {
                return client.client().complete(systemPrompt, userPrompt, quality);
            } catch (LlmUnavailableException e) {
                log.warn("Provider '{}' failed, switching to the next provider: {}",
                        client.name(), e.getMessage());
                last = e;
            }
        }
        throw new LlmUnavailableException(
                "All LLM providers failed. Last error: " + (last == null ? "unknown" : last.getMessage()), last);
    }

    record NamedClient(String name, LlmClient client) {
    }
}
