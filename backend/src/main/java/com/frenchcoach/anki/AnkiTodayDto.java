package com.frenchcoach.anki;

import java.time.LocalDate;
import java.util.List;

public record AnkiTodayDto(LocalDate date, List<AnkiCardDto> dueCards, AnkiStatsDto stats) {
}
