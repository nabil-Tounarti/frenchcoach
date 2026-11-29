package com.frenchcoach.chunks;

import java.time.LocalDate;
import java.util.List;

public record ChunksTodayDto(LocalDate date, String themeTitle, List<ChunkDto> chunks) {
}
