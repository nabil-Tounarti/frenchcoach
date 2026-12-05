package com.frenchcoach.llm;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FailoverLlmClientTest {

    @Test
    void roundRobinsAcrossProviders() {
        FailoverLlmClient client = new FailoverLlmClient(List.of(
                new FailoverLlmClient.NamedClient("a", (system, user, quality) -> "A"),
                new FailoverLlmClient.NamedClient("b", (system, user, quality) -> "B")));

        assertThat(client.complete("s", "u", true)).isEqualTo("A");
        assertThat(client.complete("s", "u", true)).isEqualTo("B");
        assertThat(client.complete("s", "u", true)).isEqualTo("A");
        assertThat(client.complete("s", "u", true)).isEqualTo("B");
    }

    @Test
    void failsOverWhenTheSelectedProviderFails() {
        AtomicInteger calls = new AtomicInteger();
        LlmClient broken = (system, user, quality) -> {
            calls.incrementAndGet();
            throw new LlmUnavailableException("429 rate limit");
        };
        LlmClient healthy = (system, user, quality) -> "B";
        FailoverLlmClient client = new FailoverLlmClient(List.of(
                new FailoverLlmClient.NamedClient("a", broken),
                new FailoverLlmClient.NamedClient("b", healthy)));

        assertThat(client.complete("s", "u", false)).isEqualTo("B");
        assertThat(calls).hasValue(1);
    }

    @Test
    void propagatesTheErrorWhenAllProvidersFail() {
        LlmClient brokenA = (system, user, quality) -> {
            throw new LlmUnavailableException("google 429");
        };
        LlmClient brokenB = (system, user, quality) -> {
            throw new LlmUnavailableException("groq 429");
        };
        FailoverLlmClient client = new FailoverLlmClient(List.of(
                new FailoverLlmClient.NamedClient("google", brokenA),
                new FailoverLlmClient.NamedClient("groq", brokenB)));

        assertThatThrownBy(() -> client.complete("s", "u", true))
                .isInstanceOf(LlmUnavailableException.class)
                .hasMessageContaining("groq 429");
    }

    @Test
    void throwsWhenNoProviderIsConfigured() {
        FailoverLlmClient client = new FailoverLlmClient(List.of());

        assertThatThrownBy(() -> client.complete("s", "u", true))
                .isInstanceOf(LlmUnavailableException.class);
    }
}
