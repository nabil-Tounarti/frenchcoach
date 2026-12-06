package com.frenchcoach.register;

import com.frenchcoach.common.TextUtil;
import com.frenchcoach.common.correction.FrenchCorrector;
import com.frenchcoach.common.model.CorrectionDto;
import com.frenchcoach.llm.LlmJsonService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class RegisterCoach {

    private static final List<String> ARGOT_MARKERS = List.of(
            "grave", "kiffer", "kiffe", "seum", "galère", "bagnole", "fric", "bosser", "boulot",
            "flipper", "flippe", "ouais", "vachement", "hyper", "nickel", "bourre", "mec", "nana",
            "se planter", "serrer la vis", "virer", "boîte", "y en a", "truc", "chaud"
    );

    private static final List<String> SOUTENU_MARKERS = List.of(
            "néanmoins", "toutefois", "en outre", "par conséquent", "il convient", "dans la mesure où",
            "s'avère", "prévaloir", "entériner", "quant à", "dès lors", "nonobstant", "à l'aune",
            "s'inscrire", "force est de constater", "demeurer", "entreprendre", "restreindre",
            "institutionnaliser", "privilégier", "opposer une résistance", "ainsi que", "au cœur de",
            "les uns", "les autres", "s'engage à"
    );

    private static final List<String> NEUTRE_MARKERS = List.of(
            "mais", "donc", "cependant", "pourtant", "par ailleurs", "en revanche", "de plus",
            "aussi", "car", "ainsi", "finalement", "beaucoup", "souvent", "de leur côté"
    );

    private final FrenchCorrector corrector;
    private final LlmJsonService llm;

    public RegisterCoach(FrenchCorrector corrector, LlmJsonService llm) {
        this.corrector = corrector;
        this.llm = llm;
    }

    public RegisterFeedbackDto feedback(RegisterExercise exercise, String register, String text,
                                        Map<String, String> variations) {
        String modelAnswer = variations.getOrDefault(register, "");
        var generated = llmFeedback(exercise, register, text);
        if (generated.isPresent()) {
            RegisterFeedbackDto dto = generated.get();
            List<CorrectionDto> corrections = new ArrayList<>(
                    dto.corrections() == null ? List.of() : dto.corrections());
            for (CorrectionDto local : corrector.analyze(text, "SOUTENU".equals(register)).corrections()) {
                boolean covered = corrections.stream().anyMatch(existing ->
                        overlaps(existing.original(), local.original()));
                if (!covered) {
                    corrections.add(local);
                }
            }
            return new RegisterFeedbackDto(
                    Math.max(0, Math.min(100, dto.score())),
                    dto.feedback() == null ? "Voici ton retour." : dto.feedback(),
                    corrections,
                    dto.modelAnswer() == null || dto.modelAnswer().isBlank() ? modelAnswer : dto.modelAnswer()
            );
        }
        return localFeedback(register, text, modelAnswer);
    }

    private java.util.Optional<RegisterFeedbackDto> llmFeedback(RegisterExercise exercise, String register, String text) {
        String system = """
                Tu es professeur de français, expert des registres. Tu évalues la réécriture d'un apprenant B2
                qui vise le C2. Tu vérifies la fidélité au sens, la cohérence du registre demandé, la correction
                de la langue et la richesse lexicale. Tu réponds UNIQUEMENT avec un objet JSON valide :
                {"score": 0-100, "feedback": "2 à 4 phrases de retour précis", "corrections": [{"original": "extrait", "corrected": "correction", "type": "grammaire|lexique|registre|orthographe", "explanation": "explication"}], "modelAnswer": "une réécriture modèle dans le registre demandé"}
                """;
        String user = """
                Texte de départ (registre neutre) :
                %s

                Registre demandé : %s.
                Réécriture de l'apprenant :
                %s
                """.formatted(exercise.getBaseText(), register, text);
        return llm.complete(system, user, RegisterFeedbackDto.class, false);
    }

    private RegisterFeedbackDto localFeedback(String register, String text, String modelAnswer) {
        String lower = text.toLowerCase(Locale.FRENCH);
        List<String> targetHits = hits(lower, markersFor(register));
        List<String> wrongHits = new ArrayList<>();
        for (String other : List.of("ARGOT", "NEUTRE", "SOUTENU")) {
            if (!other.equals(register)) {
                wrongHits.addAll(hits(lower, markersFor(other)));
            }
        }
        if ("NEUTRE".equals(register)) {
            wrongHits.removeIf(hit -> NEUTRE_MARKERS.contains(hit));
        }

        int words = TextUtil.wordCount(text);
        boolean formal = "SOUTENU".equals(register);
        FrenchCorrector.Analysis analysis = corrector.analyze(text, formal);

        int score = 52;
        score += Math.min(24, targetHits.size() * 6);
        score -= Math.min(20, wrongHits.size() * 4);
        if (words >= 40) {
            score += 10;
        } else if (words >= 25) {
            score += 4;
        } else {
            score -= 10;
        }
        score -= Math.min(10, analysis.corrections().size() * 2);
        score = Math.max(30, Math.min(95, score));

        List<String> advice = new ArrayList<>();
        switch (register) {
            case "ARGOT" -> {
                advice.add("L'argot est expressif, oral et souvent affectif : il ne se force pas.");
                if (targetHits.isEmpty()) {
                    advice.add("Ajoute au moins deux marqueurs familiers (par exemple « grave », « kiffer », « avoir le seum »).");
                }
                advice.add("Attention à ne pas glisser vers la vulgarité : l'argot reste ludique.");
            }
            case "SOUTENU" -> {
                advice.add("Le registre soutenu privilégie la nominalisation, les connecteurs et les tournures impersonnelles.");
                if (targetHits.isEmpty()) {
                    advice.add("Introduis des connecteurs comme « néanmoins », « en outre » ou « dans la mesure où ».");
                }
                advice.add("Évite les tics oraux (« du coup », « en fait ») et les phrases trop courtes.");
            }
            default -> {
                advice.add("Le registre neutre doit rester clair, poli et compréhensible par tous.");
                if (!wrongHits.isEmpty()) {
                    advice.add("Supprime les marqueurs trop familiers ou trop formels : " + String.join(", ", wrongHits) + ".");
                }
                advice.add("Veille à la précision du vocabulaire sans rechercher l'effet.");
            }
        }

        String feedback = "Ta réécriture en " + register.toLowerCase(Locale.FRENCH) + " compte " + words
                + " mots. " + (targetHits.isEmpty()
                ? "On ne sent pas encore assez le registre demandé. "
                : "On repère déjà des marqueurs pertinents (" + String.join(", ", targetHits) + "). ")
                + String.join(" ", advice);

        return new RegisterFeedbackDto(score, feedback, analysis.corrections(), modelAnswer);
    }

    private boolean overlaps(String left, String right) {
        if (left == null || right == null) {
            return false;
        }
        String a = left.strip().toLowerCase(Locale.FRENCH);
        String b = right.strip().toLowerCase(Locale.FRENCH);
        return !a.isEmpty() && !b.isEmpty() && (a.contains(b) || b.contains(a));
    }

    private List<String> markersFor(String register) {
        return switch (register) {
            case "ARGOT" -> ARGOT_MARKERS;
            case "SOUTENU" -> SOUTENU_MARKERS;
            default -> NEUTRE_MARKERS;
        };
    }

    private List<String> hits(String lowerText, List<String> markers) {
        List<String> result = new ArrayList<>();
        for (String marker : markers) {
            if (lowerText.contains(marker)) {
                result.add(marker);
            }
        }
        return result;
    }
}
