package com.frenchcoach.writing;

import com.frenchcoach.common.TextUtil;
import com.frenchcoach.common.correction.FrenchCorrector;
import com.frenchcoach.common.model.CorrectionDto;
import com.frenchcoach.common.model.VocabularyDto;
import com.frenchcoach.llm.LlmJsonService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class WritingCoach {

    private record Connector(String term, String translation, String example) {
    }

    private static final List<Connector> CONNECTORS = List.of(
            new Connector("cependant", "however", "Le dispositif séduit ; cependant, son coût reste élevé."),
            new Connector("néanmoins", "nevertheless", "Les critiques sont vives ; néanmoins, le projet avance."),
            new Connector("toutefois", "however", "Toutefois, cette solution ne convient pas à tous."),
            new Connector("en revanche", "on the other hand", "Le centre-ville gagne des habitants ; en revanche, la périphérie se vide."),
            new Connector("par conséquent", "consequently", "Les prix augmentent ; par conséquent, la demande recule."),
            new Connector("en effet", "indeed", "Le texte est convaincant : en effet, les exemples abondent."),
            new Connector("par ailleurs", "moreover", "Par ailleurs, la question du financement reste entière."),
            new Connector("en outre", "furthermore", "En outre, la mesure bénéficierait aux familles modestes."),
            new Connector("d'une part", "on the one hand", "D'une part, la réforme est urgente."),
            new Connector("d'autre part", "on the other hand", "D'autre part, elle exige des moyens considérables."),
            new Connector("certes", "admittedly", "Certes, le coût est élevé, mais le bénéfice est durable."),
            new Connector("en définitive", "ultimately", "En définitive, le compromis semble préférable."),
            new Connector("notamment", "notably", "Plusieurs secteurs sont concernés, notamment la santé."),
            new Connector("dans la mesure où", "insofar as", "La mesure est utile dans la mesure où elle protège les plus fragiles."),
            new Connector("en somme", "in short", "En somme, le débat porte moins sur les moyens que sur les priorités.")
    );

    private static final Set<String> STOP_WORDS = Set.of(
            "alors", "aujourd", "aussi", "autre", "avant", "avec", "avoir", "beaucoup", "bien", "cela",
            "cette", "comme", "comment", "dans", "depuis", "devoir", "elle", "elles", "encore", "entre",
            "être", "faire", "falloir", "leur", "leurs", "mais", "même", "nous", "parce", "peut", "plus",
            "pouvoir", "pour", "pourquoi", "quand", "quelque", "sans", "selon", "seulement", "souvent",
            "sur", "tout", "tous", "toute", "toutes", "très", "vouloir", "vous", "c'est", "qu'il", "qu'elle"
    );

    private final FrenchCorrector corrector;
    private final LlmJsonService llm;

    public WritingCoach(FrenchCorrector corrector, LlmJsonService llm) {
        this.corrector = corrector;
        this.llm = llm;
    }

    public WritingFeedbackDto feedback(String text, WritingPrompt prompt, String previousText, int attemptNumber) {
        var generated = llmFeedback(text, prompt, previousText, attemptNumber);
        if (generated.isPresent()) {
            WritingFeedbackDto dto = generated.get();
            if (dto.correctedText() == null || dto.correctedText().isBlank()) {
                dto = new WritingFeedbackDto(dto.score(), dto.summary(), safe(dto.strengths()),
                        safe(dto.improvements()), text, safe(dto.vocabulary()));
            }
            return new WritingFeedbackDto(
                    Math.max(0, Math.min(100, dto.score())),
                    dto.summary() == null ? "Voici ton retour détaillé." : dto.summary(),
                    safe(dto.strengths()),
                    safe(dto.improvements()),
                    dto.correctedText(),
                    safe(dto.vocabulary())
            );
        }
        return localFeedback(text, prompt, previousText, attemptNumber);
    }

    private java.util.Optional<WritingFeedbackDto> llmFeedback(String text, WritingPrompt prompt,
                                                               String previousText, int attemptNumber) {
        String system = """
                Tu es un correcteur de français exigeant et bienveillant, spécialiste de l'écrit argumentatif.
                L'apprenant a un niveau B2 et vise le C2. Tu évalues la langue (grammaire, orthographe, syntaxe),
                la richesse lexicale, la cohérence et l'adaptation au registre. Tu corriges réellement le texte.
                Tu réponds UNIQUEMENT avec un objet JSON valide, sans commentaire ni balise Markdown :
                {"score": 0-100, "summary": "2 à 3 phrases de synthèse", "strengths": ["3 points forts"], "improvements": [{"issue": "problème précis", "suggestion": "comment l'améliorer", "example": "exemple corrigé"}], "correctedText": "le texte intégralement corrigé", "vocabulary": [{"term": "expression utile", "translation": "traduction anglaise", "example": "phrase d'exemple"}]}
                Donne 2 à 4 améliorations concrètes et 2 à 4 expressions de vocabulaire de niveau C1/C2.
                """;
        StringBuilder user = new StringBuilder();
        user.append("Thème de la semaine : ").append(prompt.getThemeTitle()).append('\n');
        user.append("Consigne : ").append(prompt.getPrompt()).append('\n');
        user.append("Longueur demandée : ").append(prompt.getMinWords()).append(" à ")
                .append(prompt.getMaxWords()).append(" mots.\n");
        user.append("Tentative n°").append(attemptNumber).append(".\n");
        if (previousText != null && !previousText.isBlank()) {
            user.append("Version précédente de l'apprenant :\n").append(previousText).append('\n');
            user.append("Compare les deux versions et valorise les progrès dans le résumé.\n");
        }
        user.append("Texte à corriger :\n").append(text);
        return llm.complete(system, user.toString(), WritingFeedbackDto.class, true);
    }

    private WritingFeedbackDto localFeedback(String text, WritingPrompt prompt, String previousText, int attemptNumber) {
        int words = TextUtil.wordCount(text);
        String[] sentences = text.split("[.!?]+");
        long sentenceCount = java.util.Arrays.stream(sentences).filter(s -> !s.isBlank()).count();
        double averageSentence = sentenceCount == 0 ? 0 : (double) words / sentenceCount;

        FrenchCorrector.Analysis analysis = corrector.analyze(text, true);
        List<CorrectionDto> corrections = analysis.corrections();

        List<String> usedConnectors = new ArrayList<>();
        for (Connector connector : CONNECTORS) {
            if (text.toLowerCase(Locale.FRENCH).contains(connector.term())) {
                usedConnectors.add(connector.term());
            }
        }

        int score = 62;
        boolean lengthOk = words >= prompt.getMinWords() && words <= prompt.getMaxWords();
        if (lengthOk) {
            score += 15;
        } else if (words >= prompt.getMinWords() * 0.8) {
            score += 7;
        } else {
            score -= 5;
        }
        score += Math.min(12, usedConnectors.size() * 3);
        if (averageSentence >= 12 && averageSentence <= 28) {
            score += 5;
        }
        score -= Math.min(18, corrections.size() * 3);
        if (attemptNumber > 1) {
            score += 3;
        }
        score = Math.max(35, Math.min(95, score));

        List<String> strengths = new ArrayList<>();
        if (lengthOk) {
            strengths.add("Le format demandé est respecté (" + words + " mots).");
        }
        if (usedConnectors.size() >= 3) {
            strengths.add("Tu relies tes idées avec des connecteurs variés (" + String.join(", ", usedConnectors.subList(0, 3)) + ").");
        }
        if (averageSentence >= 12 && averageSentence <= 28) {
            strengths.add("Ton rythme de phrase est équilibré (environ " + Math.round(averageSentence) + " mots par phrase).");
        }
        if (corrections.isEmpty()) {
            strengths.add("Aucune erreur bloquante n'a été détectée par l'analyse locale.");
        }
        if (attemptNumber > 1) {
            strengths.add("Tu réécris ton texte : c'est le geste qui fait vraiment progresser.");
        }
        if (strengths.isEmpty()) {
            strengths.add("Tu prends le temps de développer un point de vue personnel.");
        }

        List<ImprovementDto> improvements = new ArrayList<>();
        if (words < prompt.getMinWords()) {
            improvements.add(new ImprovementDto(
                    "Le texte est un peu court (" + words + " mots).",
                    "Développe un exemple concret ou une objection pour atteindre " + prompt.getMinWords() + " mots.",
                    "Ajoute un paragraphe : « Prenons un exemple précis : dans mon entourage, … »."));
        } else if (words > prompt.getMaxWords()) {
            improvements.add(new ImprovementDto(
                    "Le texte dépasse la limite (" + words + " mots).",
                    "Supprime les redondances et les phrases qui n'ajoutent pas d'argument.",
                    "Remplace deux phrases faibles par une seule phrase dense."));
        }
        if (usedConnectors.size() < 3) {
            improvements.add(new ImprovementDto(
                    "Les liens logiques sont encore peu visibles.",
                    "Ajoute des connecteurs pour guider le lecteur.",
                    "« Certes, … ; néanmoins, … » ou « Par conséquent, … »."));
        }
        int added = 0;
        for (CorrectionDto correction : corrections) {
            if (added >= 3) {
                break;
            }
            improvements.add(new ImprovementDto(
                    "« " + correction.original() + " » : " + correction.explanation(),
                    "Corrige en « " + correction.corrected() + " ».",
                    correction.corrected()));
            added++;
        }
        String repeated = mostRepeatedWord(text);
        if (repeated != null) {
            improvements.add(new ImprovementDto(
                    "Le mot « " + repeated + " » revient plusieurs fois.",
                    "Cherche des synonymes ou reformule pour éviter la répétition.",
                    "Varie avec une expression équivalente plutôt qu'un synonyme approximatif."));
        }
        if (improvements.isEmpty()) {
            improvements.add(new ImprovementDto(
                    "Le texte est solide ; il reste à gagner en précision.",
                    "Remplace deux formulations courantes par des tournures plus soutenues.",
                    "« Il y a beaucoup de » → « Le nombre de … ne cesse de croître »."));
        }

        List<VocabularyDto> vocabulary = new ArrayList<>();
        for (Connector connector : CONNECTORS) {
            if (vocabulary.size() >= 3) {
                break;
            }
            if (!usedConnectors.contains(connector.term())) {
                vocabulary.add(new VocabularyDto(connector.term(), connector.translation(), connector.example()));
            }
        }

        String summary;
        if (attemptNumber > 1 && previousText != null) {
            summary = "Version " + attemptNumber + " : ton texte compte " + words + " mots (contre "
                    + TextUtil.wordCount(previousText) + " précédemment). La réécriture est le bon réflexe ; "
                    + "concentre-toi maintenant sur les points ci-dessous.";
        } else {
            summary = "Ton texte compte " + words + " mots. " + (lengthOk
                    ? "Le format est respecté. "
                    : "Attention à la longueur demandée (" + prompt.getMinWords() + " à " + prompt.getMaxWords() + " mots). ")
                    + (corrections.isEmpty()
                    ? "L'analyse locale ne relève pas d'erreur bloquante ; le travail porte surtout sur la précision et la nuance."
                    : "L'analyse locale relève " + corrections.size() + " point(s) à corriger, détaillés ci-dessous.");
        }

        return new WritingFeedbackDto(score, summary, strengths, improvements, analysis.correctedText(), vocabulary);
    }

    private String mostRepeatedWord(String text) {
        Map<String, Long> counts = java.util.Arrays.stream(text.toLowerCase(Locale.FRENCH).split("[^\\p{L}]+"))
                .filter(word -> word.length() > 5 && !STOP_WORDS.contains(word))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        return counts.entrySet().stream()
                .filter(entry -> entry.getValue() >= 3)
                .max(Comparator.comparingLong(Map.Entry::getValue))
                .map(Map.Entry::getKey)
                .orElse(null);
    }

    private <T> List<T> safe(List<T> value) {
        return value == null ? List.of() : value;
    }
}
