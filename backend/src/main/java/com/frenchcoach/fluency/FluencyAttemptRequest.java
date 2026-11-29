package com.frenchcoach.fluency;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record FluencyAttemptRequest(
        @Min(value = 1, message = "Le passage doit être compris entre 1 et 3")
        @Max(value = 3, message = "Le passage doit être compris entre 1 et 3")
        int round,
        @Min(value = 5, message = "La durée doit être d'au moins 5 secondes")
        @Max(value = 3600, message = "La durée ne peut pas dépasser une heure")
        int durationSeconds,
        @Min(value = 0, message = "Le nombre de mots ne peut pas être négatif")
        int wordCountSpoken,
        @Size(max = 8000, message = "La transcription est trop longue")
        String transcript
) {
}
