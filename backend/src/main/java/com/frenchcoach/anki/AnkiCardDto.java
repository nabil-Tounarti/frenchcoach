package com.frenchcoach.anki;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record AnkiCardDto(
        Long id,
        String front,
        String back,
        String explanation,
        List<String> synonyms,
        String example,
        List<String> tags,
        String source,
        double easeFactor,
        int intervalDays,
        int repetitions,
        int lapses,
        LocalDate dueDate,
        Instant createdAt,
        Instant lastReviewedAt
) {
}
