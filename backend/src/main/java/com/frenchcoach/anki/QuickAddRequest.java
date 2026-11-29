package com.frenchcoach.anki;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * A word or expression selected by the learner (in the chat, in a text…).
 * The backend enriches it before creating the card.
 */
public record QuickAddRequest(
        @NotBlank(message = "Le mot ou l'expression est obligatoire")
        @Size(max = 200, message = "Le terme est trop long")
        String term,
        @Size(max = 4000, message = "Le contexte est trop long")
        String context,
        String source
) {
}
