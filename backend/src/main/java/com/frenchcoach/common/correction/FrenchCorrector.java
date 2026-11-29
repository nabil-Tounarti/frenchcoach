package com.frenchcoach.common.correction;

import com.frenchcoach.common.model.CorrectionDto;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Small deterministic French corrector used when the LLM is unavailable.
 * It only flags patterns that are unambiguously wrong (or register issues in
 * formal mode), so it never invents corrections.
 */
@Component
public class FrenchCorrector {

    public record Analysis(String correctedText, List<CorrectionDto> corrections) {
    }

    private record Rule(Pattern pattern, String replacement, String type, String explanation, boolean formalOnly) {
    }

    private static final List<Rule> RULES = List.of(
            rule("\\bà le\\b", "au", "grammaire",
                    "Contraction obligatoire : « à le » devient « au »."),
            rule("\\bà les\\b", "aux", "grammaire",
                    "Contraction obligatoire : « à les » devient « aux »."),
            rule("\\bde le\\b", "du", "grammaire",
                    "Contraction obligatoire : « de le » devient « du »."),
            rule("\\bde les\\b", "des", "grammaire",
                    "Contraction obligatoire : « de les » devient « des »."),
            rule("\\bbeaucoup des\\b", "beaucoup de", "grammaire",
                    "Après un adverbe de quantité, on emploie « de » : beaucoup de livres."),
            rule("\\bplus meilleur(e?s?)\\b", "meilleur$1", "grammaire",
                    "« Meilleur » est déjà un comparatif : on ne dit pas « plus meilleur »."),
            rule("\\btrès unique\\b", "unique", "grammaire",
                    "« Unique » est un adjectif absolu : il ne se gradue pas."),
            rule("\\bcomme même\\b", "quand même", "orthographe",
                    "L'expression correcte est « quand même »."),
            rule("\\bentrain de\\b", "en train de", "orthographe",
                    "On écrit « en train de » (locution verbale)."),
            rule("\\bparmis\\b", "parmi", "orthographe",
                    "« Parmi » ne prend pas de s final."),
            rule("\\bmalgrès\\b", "malgré", "orthographe",
                    "« Malgré » ne prend pas d'accent grave."),
            rule("\\bquelque soit\\b", "quelle que soit", "grammaire",
                    "On écrit « quelle que soit » : le déterminant s'accorde avec le sujet."),
            rule("\\bse sont (des|les|mes|tes|ses|nos|vos|leurs)\\b", "ce sont $1", "grammaire",
                    "Ici « ce sont » est le présentatif ; « se sont » est un verbe pronominal."),
            rule("\\bsi j'aurais\\b", "si j'avais", "grammaire",
                    "Après « si » conditionnel, on emploie l'imparfait, jamais le conditionnel."),
            rule("\\bsi j'aurai\\b", "si j'avais", "grammaire",
                    "Après « si » conditionnel, on emploie l'imparfait, jamais le futur."),
            rule("\\bavant de que\\b", "avant que", "grammaire",
                    "On dit « avant que » (ou « avant de » + infinitif), jamais « avant de que »."),
            rule("\\bvoire même\\b", "voire", "style",
                    "« Voire » suffit : « voire même » est un pléonasme."),
            rule("\\bau jour d'aujourd'hui\\b", "aujourd'hui", "style",
                    "« Au jour d'aujourd'hui » est un pléonasme ; dites simplement « aujourd'hui »."),
            rule("\\bau niveau de\\b", "en ce qui concerne", "registre",
                    "« Au niveau de » est souvent un tic de langage ; préférez « en ce qui concerne » ou « pour ».",
                    true),
            rule("\\bdu coup\\b", "par conséquent", "registre",
                    "À l'écrit soutenu, remplacez « du coup » par « par conséquent », « donc » ou « dès lors ».",
                    true),
            rule("\\bpar contre\\b", "en revanche", "registre",
                    "« Par contre » est familier à l'écrit ; préférez « en revanche » ou « toutefois ».",
                    true),
            rule("\\bdes fois\\b", "parfois", "registre",
                    "« Des fois » est oral ; à l'écrit, employez « parfois ».",
                    true),
            rule("\\bça\\b", "cela", "registre",
                    "Dans un registre soutenu, « cela » remplace « ça ».",
                    true)
    );

    private static Rule rule(String regex, String replacement, String type, String explanation) {
        return rule(regex, replacement, type, explanation, false);
    }

    private static Rule rule(String regex, String replacement, String type, String explanation, boolean formalOnly) {
        return new Rule(Pattern.compile(regex,
                        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS),
                replacement, type, explanation, formalOnly);
    }

    public Analysis analyze(String text) {
        return analyze(text, false);
    }

    public Analysis analyze(String text, boolean formal) {
        if (text == null || text.isBlank()) {
            return new Analysis("", List.of());
        }
        String corrected = text;
        List<CorrectionDto> corrections = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();

        for (Rule rule : RULES) {
            if (rule.formalOnly() && !formal) {
                continue;
            }
            Matcher matcher = rule.pattern().matcher(corrected);
            List<String> found = new ArrayList<>();
            while (matcher.find()) {
                found.add(matcher.group());
            }
            if (found.isEmpty()) {
                continue;
            }
            corrected = rule.pattern().matcher(corrected).replaceAll(rule.replacement());
            for (String original : found) {
                String key = original.toLowerCase() + "->" + rule.replacement().toLowerCase();
                if (seen.add(key)) {
                    corrections.add(new CorrectionDto(original, rule.replacement(), rule.type(), rule.explanation()));
                }
            }
        }
        return new Analysis(corrected, corrections);
    }
}
