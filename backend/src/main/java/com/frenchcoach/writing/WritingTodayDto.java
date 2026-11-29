package com.frenchcoach.writing;

import java.time.LocalDate;
import java.util.List;

public record WritingTodayDto(
        LocalDate date,
        WritingPromptDto prompt,
        List<WritingSubmissionDto> submissions,
        boolean completed
) {
}
