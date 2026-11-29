package com.frenchcoach.writing;

import java.time.Instant;
import java.util.List;

public record WritingSubmissionDto(
        Long id,
        int attemptNumber,
        String text,
        int wordCount,
        WritingFeedbackDto feedback,
        Instant createdAt
) {
}
