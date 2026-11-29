package com.frenchcoach.anki;

import java.time.Instant;

public record AnkiReviewDto(
        Long id,
        Long cardId,
        int quality,
        int previousInterval,
        int newInterval,
        double previousEase,
        double newEase,
        Instant reviewedAt
) {
}
