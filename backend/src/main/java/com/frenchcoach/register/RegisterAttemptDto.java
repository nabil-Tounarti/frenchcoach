package com.frenchcoach.register;

import java.time.Instant;

public record RegisterAttemptDto(
        Long id,
        String register,
        String text,
        RegisterFeedbackDto feedback,
        Instant createdAt
) {
}
