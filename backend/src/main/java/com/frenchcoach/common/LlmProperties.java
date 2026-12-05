package com.frenchcoach.common;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "llm")
public class LlmProperties {

  private String baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai";
  private String apiKey = "";
  private Model model = new Model();
  private int timeoutSeconds = 180;
  private List<Provider> providers = new ArrayList<>();

  public String getBaseUrl() {
    return baseUrl;
  }

  public void setBaseUrl(String baseUrl) {
    this.baseUrl = baseUrl;
  }

  public String getApiKey() {
    return apiKey;
  }

  public void setApiKey(String apiKey) {
    this.apiKey = apiKey;
  }

  public Model getModel() {
    return model;
  }

  public void setModel(Model model) {
    this.model = model;
  }

  public int getTimeoutSeconds() {
    return timeoutSeconds;
  }

  public void setTimeoutSeconds(int timeoutSeconds) {
    this.timeoutSeconds = timeoutSeconds;
  }

  public List<Provider> getProviders() {
    return providers;
  }

  public void setProviders(List<Provider> providers) {
    this.providers = providers == null ? new ArrayList<>() : providers;
  }

  /**
   * Providers that actually have an API key, in configuration order.
   * Falls back to the legacy single-provider keys (base-url/api-key/model)
   * when no provider list is configured, so existing setups keep working.
   */
  public List<Provider> resolvedProviders() {
    List<Provider> configured = providers.stream()
        .filter(provider -> provider.getApiKey() != null && !provider.getApiKey().isBlank())
        .toList();
    if (!configured.isEmpty()) {
      return configured;
    }
    if (apiKey != null && !apiKey.isBlank()) {
      Provider legacy = new Provider();
      legacy.setName("default");
      legacy.setBaseUrl(baseUrl);
      legacy.setApiKey(apiKey);
      legacy.setModel(model);
      return List.of(legacy);
    }
    return List.of();
  }

  public boolean isConfigured() {
    return !resolvedProviders().isEmpty();
  }

  public static class Provider {
    private String name = "provider";
    private String baseUrl = "";
    private String apiKey = "";
    private Model model = new Model();

    public String getName() {
      return name;
    }

    public void setName(String name) {
      this.name = name;
    }

    public String getBaseUrl() {
      return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
      this.baseUrl = baseUrl;
    }

    public String getApiKey() {
      return apiKey;
    }

    public void setApiKey(String apiKey) {
      this.apiKey = apiKey;
    }

    public Model getModel() {
      return model;
    }

    public void setModel(Model model) {
      this.model = model;
    }
  }

  public static class Model {
    private String fast = "gemini-3.5-flash-lite";
    private String quality = "gemini-3.5-flash-lite";

    public String getFast() {
      return fast;
    }

    public void setFast(String fast) {
      this.fast = fast;
    }

    public String getQuality() {
      return quality;
    }

    public void setQuality(String quality) {
      this.quality = quality;
    }
  }
}
