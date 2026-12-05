package com.frenchcoach.anki;

import java.time.Instant;
import java.time.LocalDate;

public record ErrorEntryDto(
        Long id,
        String source,
        String original,
        String corrected,
        String explanation,
        String context,
        String type,
        String status,
        Long cardId,
        LocalDate errorDay,
        Instant createdAt
) {
}
