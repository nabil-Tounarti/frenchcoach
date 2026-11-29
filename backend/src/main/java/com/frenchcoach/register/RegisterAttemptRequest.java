package com.frenchcoach.register;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterAttemptRequest(
        @NotBlank(message = "Le registre est obligatoire")
        @Pattern(regexp = "ARGOT|NEUTRE|SOUTENU", message = "Le registre doit être ARGOT, NEUTRE ou SOUTENU")
        String register,
        @NotBlank(message = "Le texte ne peut pas être vide")
        @Size(max = 5000, message = "Le texte est trop long")
        String text
) {
}
