package com.frenchcoach.anki;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record AnkiReviewRequest(
        @Min(value = 0, message = "La note doit être comprise entre 0 et 5")
        @Max(value = 5, message = "La note doit être comprise entre 0 et 5")
        int quality
) {
}
