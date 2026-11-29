package com.frenchcoach.writing;

import java.time.LocalDate;
import java.util.List;

public record WritingPromptDto(
        Long id,
        LocalDate day,
        String title,
        String prompt,
        int minWords,
        int maxWords,
        List<String> tips,
        String themeTitle
) {
}
