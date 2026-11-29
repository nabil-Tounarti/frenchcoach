package com.frenchcoach.theme;

import java.time.LocalDate;
import java.util.List;

public record ThemeDto(
        Long id,
        String weekKey,
        LocalDate weekStart,
        String title,
        String summary,
        List<String> keywords,
        List<ArticleDto> articles,
        List<String> headlines,
        boolean generatedByLlm
) {
}
