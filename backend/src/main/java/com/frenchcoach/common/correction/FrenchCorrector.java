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
                    true),
            rule("\\bles\\s+jeune\\b", "les jeunes", "grammaire",
                    "« Jeune » s'accorde au pluriel après « les » : les jeunes."),
            rule("\\bles\\s+seul\\b", "les seuls", "grammaire",
                    "« Seul » s'accorde au pluriel après « les » : les seuls."),
            rule("\\bles\\s+grand\\b", "les grands", "grammaire",
                    "« Grand » s'accorde au pluriel après « les » : les grands."),
            rule("\\bles\\s+petit\\b", "les petits", "grammaire",
                    "« Petit » s'accorde au pluriel après « les » : les petits."),
            rule("\\bles\\s+premier\\b", "les premiers", "grammaire",
                    "« Premier » s'accorde au pluriel après « les » : les premiers."),
            rule("\\bles\\s+dernier\\b", "les derniers", "grammaire",
                    "« Dernier » s'accorde au pluriel après « les » : les derniers."),
            rule("\\b(ils|elles|les\\s+[\\p{L}]+s(?:\\s+[\\p{L}]+){0,4})\\s+ne\\s+verifie\\b",
                    "$1 ne vérifient", "grammaire",
                    "Avec un sujet pluriel, le verbe se conjugue au pluriel et « vérifient » prend un accent aigu."),
            rule("\\b(ils|elles)\\s+verifie\\b",
                    "$1 vérifient", "grammaire",
                    "Avec « ils » ou « elles », on écrit « vérifient »."),
            rule("\\b(ils|elles|les\\s+[\\p{L}]+s(?:\\s+[\\p{L}]+){0,4})\\s+ne\\s+(lise|mange|parle|regarde|pense|aime|travaille|joue|cherche|verifie|vérifie)\\b",
                    "$1 ne $2nt", "grammaire",
                    "Avec un sujet pluriel, le verbe se conjugue au pluriel : ils ne lisent pas."),
            rule("\\b(ils|elles)\\s+(lise|mange|parle|regarde|pense|aime|travaille|joue|cherche|verifie|vérifie)\\b",
                    "$1 $2nt", "grammaire",
                    "Avec « ils » ou « elles », le verbe se termine par -ent : ils lisent."),
            rule("\\bc est\\b", "c'est", "orthographe",
                    "On écrit « c'est » avec une apostrophe."),
            rule("\\bce est\\b", "c'est", "orthographe",
                    "On écrit « c'est » avec une apostrophe."),
            rule("\\bc etait\\b", "c'était", "orthographe",
                    "On écrit « c'était » avec une apostrophe."),
            rule("\\bje ai\\b", "j'ai", "orthographe",
                    "On écrit « j'ai » avec une apostrophe."),
            rule("\\bj ai\\b", "j'ai", "orthographe",
                    "On écrit « j'ai » avec une apostrophe."),
            rule("\\bje aime\\b", "j'aime", "orthographe",
                    "On écrit « j'aime » avec une apostrophe."),
            rule("\\bje espere\\b", "j'espère", "orthographe",
                    "On écrit « j'espère » avec une apostrophe."),
            rule("\\bfair attention\\b", "faire attention", "orthographe",
                    "L'infinitif est « faire » : faire attention."),
            rule("\\bfair partie\\b", "faire partie", "orthographe",
                    "L'infinitif est « faire » : faire partie."),
            rule("\\bverifie\\b", "vérifie", "orthographe",
                    "« Vérifie » prend un accent aigu."),
            rule("\\bverifient\\b", "vérifient", "orthographe",
                    "« Vérifient » prend un accent aigu."),
            rule("\\bverifier\\b", "vérifier", "orthographe",
                    "« Vérifier » prend un accent aigu."),
            rule("\\bpreferent\\b", "préfèrent", "orthographe",
                    "« Préfèrent » prend un accent aigu puis un accent grave."),
            rule("\\bprefere\\b", "préfère", "orthographe",
                    "« Préfère » prend un accent aigu puis un accent grave."),
            rule("\\breseaux\\b", "réseaux", "orthographe",
                    "« Réseaux » prend un accent aigu."),
            rule("\\breseau\\b", "réseau", "orthographe",
                    "« Réseau » prend un accent aigu."),
            rule("\\binteressant(e?s?)\\b", "intéressant$1", "orthographe",
                    "« Intéressant » prend un accent aigu."),
            rule("\\bdevelopper\\b", "développer", "orthographe",
                    "« Développer » prend un accent aigu."),
            rule("\\bdeveloppement\\b", "développement", "orthographe",
                    "« Développement » prend un accent aigu."),
            rule("\\beconomie\\b", "économie", "orthographe",
                    "« Économie » prend un accent aigu."),
            rule("\\bsociete\\b", "société", "orthographe",
                    "« Société » prend un accent aigu."),
            rule("\\bprobleme\\b", "problème", "orthographe",
                    "« Problème » prend un accent grave."),
            rule("\\bexperience\\b", "expérience", "orthographe",
                    "« Expérience » prend un accent aigu."),
            rule("\\binteret\\b", "intérêt", "orthographe",
                    "« Intérêt » prend un accent aigu et un accent circonflexe."),
            rule("\\bactualite\\b", "actualité", "orthographe",
                    "« Actualité » prend un accent aigu."),
            rule("\\bverite\\b", "vérité", "orthographe",
                    "« Vérité » prend un accent aigu."),
            rule("\\bapres\\b", "après", "orthographe",
                    "« Après » prend un accent grave."),
            rule("\\bdeja\\b", "déjà", "orthographe",
                    "« Déjà » prend un accent aigu et un accent grave."),
            rule("\\bmeme\\b", "même", "orthographe",
                    "« Même » prend un accent circonflexe."),
            rule("\\becole\\b", "école", "orthographe",
                    "« École » prend un accent aigu."),
            rule("\\bsecurite\\b", "sécurité", "orthographe",
                    "« Sécurité » prend un accent aigu."),
            rule("\\bqualite\\b", "qualité", "orthographe",
                    "« Qualité » prend un accent aigu."),
            rule("\\bbeacoup\\b", "beaucoup", "orthographe",
                    "On écrit « beaucoup »."),
            rule("\\bbeaucoup de des\\b", "beaucoup de", "grammaire",
                    "Après « beaucoup de », on ne répète pas « des ».")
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
                // Expand group references ($1, $2…) against the matched extract so
                // the learner sees the real correction, not the replacement pattern.
                String fixed = rule.pattern().matcher(original).replaceAll(rule.replacement());
                String key = original.toLowerCase() + "->" + fixed.toLowerCase();
                if (seen.add(key)) {
                    corrections.add(new CorrectionDto(original, fixed, rule.type(), rule.explanation()));
                }
            }
        }
        // A later rule can "re-correct" a word inside an earlier correction
        // (e.g. agreement first, then accents). Keep the richer, earlier entry.
        List<CorrectionDto> filtered = new ArrayList<>();
        for (CorrectionDto correction : corrections) {
            String original = correction.original().toLowerCase();
            boolean coveredByPrevious = filtered.stream()
                    .anyMatch(previous -> previous.corrected().toLowerCase().contains(original));
            if (!coveredByPrevious) {
                filtered.add(correction);
            }
        }
        return new Analysis(corrected, filtered);
    }
}
