package com.frenchcoach.fluency;

import java.time.LocalDate;
import java.util.List;

public record FluencyTodayDto(
        LocalDate date,
        String title,
        String text,
        int wordCount,
        String themeTitle,
        List<FluencyRoundDto> rounds,
        List<FluencyAttemptDto> attempts,
        Integer bestWpm,
        boolean completed
) {
}
