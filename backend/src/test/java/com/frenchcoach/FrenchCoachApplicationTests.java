package com.frenchcoach;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FrenchCoachApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void todayEndpointReturnsThemeAndProgress() throws Exception {
        mockMvc.perform(get("/api/today"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.theme.title").isNotEmpty())
                .andExpect(jsonPath("$.progress.length()").value(6))
                .andExpect(jsonPath("$.anki.total").isNumber());
    }

    @Test
    void fluencyAttemptIsRecorded() throws Exception {
        mockMvc.perform(post("/api/fluency/attempts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"round":1,"durationSeconds":240,"wordCountSpoken":300,"transcript":""}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attempts.length()").value(1))
                .andExpect(jsonPath("$.bestWpm").value(75));
    }

    @Test
    void chatMessageGetsACoachReplyEvenWithoutLlm() throws Exception {
        // The app must stay usable without an API key: the local corrector and
        // friend-like fallback replies take over.
        mockMvc.perform(post("/api/chat/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"Je vais à le marché pour acheter des légumes."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assistantMessage.content").isNotEmpty())
                .andExpect(jsonPath("$.userMessage.corrections.length()").value(1))
                .andExpect(jsonPath("$.pendingErrors").value(1));
    }

    @Test
    void chunksAreGeneratedDaily() throws Exception {
        mockMvc.perform(get("/api/chunks/today"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chunks.length()").value(12))
                .andExpect(jsonPath("$.chunks[0].register").isNotEmpty());
    }
}
