package com.frenchcoach.fluency;

import java.time.Instant;

public record FluencyAttemptDto(
        Long id,
        int round,
        int durationSeconds,
        int wordCountSpoken,
        int wpm,
        String transcript,
        Instant createdAt
) {
}
