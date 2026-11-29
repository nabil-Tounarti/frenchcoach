package com.frenchcoach.anki;

public record AnkiStatsDto(
        long total,
        long due,
        long reviewedToday,
        long newToday,
        double retentionRate
) {
}
