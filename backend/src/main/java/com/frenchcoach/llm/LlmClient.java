package com.frenchcoach.llm;

public interface LlmClient {

    /**
     * @param quality when true, use the higher quality (and slower) model
     * @return the raw assistant message content
     */
    String complete(String systemPrompt, String userPrompt, boolean quality);
}
