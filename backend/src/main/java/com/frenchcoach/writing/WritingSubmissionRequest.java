package com.frenchcoach.writing;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record WritingSubmissionRequest(
        @NotBlank(message = "Le texte ne peut pas être vide")
        @Size(max = 20000, message = "Le texte est trop long (20000 caractères maximum)")
        String text
) {
}
