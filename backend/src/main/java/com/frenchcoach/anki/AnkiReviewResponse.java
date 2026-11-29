package com.frenchcoach.anki;

public record AnkiReviewResponse(AnkiCardDto card, AnkiReviewDto review, AnkiStatsDto stats) {
}
