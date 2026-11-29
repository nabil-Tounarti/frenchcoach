package com.frenchcoach.today;

import com.frenchcoach.anki.AnkiStatsDto;
import com.frenchcoach.theme.ThemeDto;

import java.time.LocalDate;
import java.util.List;

public record TodayDto(
        LocalDate date,
        String weekday,
        ThemeDto theme,
        List<ProgressItemDto> progress,
        int completed,
        int total,
        int streak,
        AnkiStatsDto anki
) {
}
