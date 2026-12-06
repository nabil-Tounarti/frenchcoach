package com.frenchcoach.anki;

import com.frenchcoach.common.DayService;
import com.frenchcoach.common.JsonStore;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Seeds a small deck of high-value B2→C2 cards on first launch so the
 * Anki module is immediately usable.
 */
@Component
public class AnkiSeeder implements ApplicationRunner {

    private final AnkiCardRepository cards;
    private final DayService days;
    private final JsonStore json;

    public AnkiSeeder(AnkiCardRepository cards, DayService days, JsonStore json) {
        this.cards = cards;
        this.days = days;
        this.json = json;
    }

    private record Seed(String front, String back, String example, List<String> tags) {
    }

    private static final List<Seed> SEEDS = List.of(
            new Seed("Je suis allé ___ marché.", "au", "Je suis allé au marché ce matin.",
                    List.of("grammaire", "contractions")),
            new Seed("Il faut que je ___ (faire) attention.", "fasse",
                    "Il faut que je fasse attention à mon accent.", List.of("grammaire", "subjonctif")),
            new Seed("Bien qu'il ___ (pleuvoir), nous sommes sortis.", "pleuve",
                    "Bien qu'il pleuve, nous sortons.", List.of("grammaire", "subjonctif")),
            new Seed("Je doute qu'elle ___ (venir) ce soir.", "vienne",
                    "Je doute qu'elle vienne ce soir.", List.of("grammaire", "subjonctif")),
            new Seed("Si j'___ (avoir) le temps, je viendrais.", "avais",
                    "Si j'avais le temps, je viendrais avec toi.", List.of("grammaire", "conditionnel")),
            new Seed("Elle s'est ___ (rendre) compte de son erreur.", "rendu compte",
                    "Elle s'est rendu compte de son erreur.", List.of("grammaire", "accord")),
            new Seed("Nous nous sommes ___ (parler) hier soir.", "parlé",
                    "Nous nous sommes parlé hier soir.", List.of("grammaire", "accord")),
            new Seed("Ces livres, je les ai ___ (lire) en une semaine.", "lus",
                    "Ces livres, je les ai lus en une semaine.", List.of("grammaire", "accord")),
            new Seed("___ que je sache, il n'est pas encore parti.", "Autant",
                    "Autant que je sache, il n'est pas encore parti.", List.of("expression", "soutenu")),
            new Seed("Il a ___ (résoudre) le problème en cinq minutes.", "résolu",
                    "Il a résolu le problème en cinq minutes.", List.of("grammaire", "participe")),
            new Seed("Je me suis ___ (apercevoir) de mon erreur.", "aperçu",
                    "Je me suis aperçu de mon erreur.", List.of("grammaire", "participe")),
            new Seed("Elle est ___ (naître) en 1990.", "née",
                    "Elle est née en 1990.", List.of("grammaire", "accord")),
            new Seed("Nous avons ___ (craindre) le pire.", "craint",
                    "Nous avons craint le pire.", List.of("grammaire", "participe")),
            new Seed("Il ne pense pas qu'il ___ (avoir) raison.", "ait",
                    "Il ne pense pas qu'il ait raison.", List.of("grammaire", "subjonctif")),
            new Seed("Après qu'il ___ (partir), tout a changé.", "est parti",
                    "Après qu'il est parti, tout a changé.", List.of("grammaire", "indicatif")),
            new Seed("___ le mauvais temps, nous sommes sortis.", "Malgré",
                    "Malgré le mauvais temps, nous sommes sortis.", List.of("grammaire", "prépositions")),
            new Seed("Mettre les points sur les i", "Clarifier les choses fermement, sans ambiguïté.",
                    "Mettons les points sur les i : je ne suis pas d'accord.", List.of("expression", "idiome")),
            new Seed("Avoir le cafard", "Être triste, déprimé.", "Il a le cafard depuis son départ.",
                    List.of("expression", "idiome")),
            new Seed("Tomber dans les pommes", "S'évanouir.", "Elle est tombée dans les pommes en pleine réunion.",
                    List.of("expression", "familier")),
            new Seed("Coûter les yeux de la tête", "Coûter extrêmement cher.",
                    "Cet appartement coûte les yeux de la tête.", List.of("expression", "idiome")),
            new Seed("Rester de marbre", "Ne montrer aucune émotion.",
                    "Face aux critiques, il est resté de marbre.", List.of("expression", "idiome")),
            new Seed("Faire chou blanc", "Échouer, ne rien obtenir.",
                    "La négociation a fait chou blanc.", List.of("expression", "idiome")),
            new Seed("Mettre de l'eau dans son vin", "Modérer ses exigences, faire des concessions.",
                    "Il a mis de l'eau dans son vin pour trouver un accord.", List.of("expression", "idiome")),
            new Seed("En avoir marre", "En avoir assez (registre familier).",
                    "J'en ai marre de ces réunions inutiles.", List.of("expression", "registre")),
            new Seed("Il n'y a pas de fumée sans feu", "Toute rumeur a un fond de vérité.",
                    "Il n'y a pas de fumée sans feu : cette histoire cache quelque chose.",
                    List.of("proverbe", "soutenu"))
    );

    private static final Map<String, String> EXPLANATIONS = Map.ofEntries(
            Map.entry("Je suis allé ___ marché.", "À + le se contracte obligatoirement en « au » : aller au marché."),
            Map.entry("Il faut que je ___ (faire) attention.", "« Il faut que » exige le subjonctif : que je fasse."),
            Map.entry("Bien qu'il ___ (pleuvoir), nous sommes sortis.", "« Bien que » exige le subjonctif : qu'il pleuve."),
            Map.entry("Je doute qu'elle ___ (venir) ce soir.", "Le doute entraîne le subjonctif : qu'elle vienne."),
            Map.entry("Si j'___ (avoir) le temps, je viendrais.", "Après « si » conditionnel, on emploie l'imparfait, jamais le conditionnel."),
            Map.entry("Elle s'est ___ (rendre) compte de son erreur.", "« Se rendre compte » : le participe reste invariable (rendu compte)."),
            Map.entry("Nous nous sommes ___ (parler) hier soir.", "« Se parler » : le pronom est indirect, le participe ne s'accorde pas (parlé)."),
            Map.entry("Ces livres, je les ai ___ (lire) en une semaine.", "Avec « avoir », le participe s'accorde avec le COD placé avant : les ai lus."),
            Map.entry("___ que je sache, il n'est pas encore parti.", "Locution figée au subjonctif : autant que je sache."),
            Map.entry("Il a ___ (résoudre) le problème en cinq minutes.", "Participe passé de « résoudre » : résolu."),
            Map.entry("Je me suis ___ (apercevoir) de mon erreur.", "« S'apercevoir de » : le pronom est indirect, pas d'accord (aperçu)."),
            Map.entry("Elle est ___ (naître) en 1990.", "Avec « être », le participe s'accorde avec le sujet : elle est née."),
            Map.entry("Nous avons ___ (craindre) le pire.", "Participe passé de « craindre » : craint."),
            Map.entry("Il ne pense pas qu'il ___ (avoir) raison.", "La négation d'opinion entraîne le subjonctif : qu'il ait raison."),
            Map.entry("Après qu'il ___ (partir), tout a changé.", "« Après que » se construit avec l'indicatif : après qu'il est parti."),
            Map.entry("___ le mauvais temps, nous sommes sortis.", "« Malgré » est suivi d'un nom ; « bien que » d'un verbe."),
            Map.entry("Mettre les points sur les i", "Clarifier les choses fermement, sans laisser d'ambiguïté."),
            Map.entry("Avoir le cafard", "Être triste, déprimé, sans enthousiasme."),
            Map.entry("Tomber dans les pommes", "S'évanouir, perdre connaissance."),
            Map.entry("Coûter les yeux de la tête", "Coûter extrêmement cher."),
            Map.entry("Rester de marbre", "Ne montrer aucune émotion, rester impassible."),
            Map.entry("Faire chou blanc", "Échouer, ne rien obtenir dans une tentative."),
            Map.entry("Mettre de l'eau dans son vin", "Modérer ses exigences, accepter des concessions."),
            Map.entry("En avoir marre", "En avoir assez ; expression familière à éviter à l'écrit soutenu."),
            Map.entry("Il n'y a pas de fumée sans feu", "Toute rumeur a un fond de vérité.")
    );

    private static final Map<String, List<String>> SYNONYMS = Map.ofEntries(
            Map.entry("Mettre les points sur les i", List.of("clarifier", "mettre les choses au clair", "recadrer")),
            Map.entry("Avoir le cafard", List.of("avoir le blues", "être déprimé", "broyer du noir")),
            Map.entry("Tomber dans les pommes", List.of("s'évanouir", "perdre connaissance", "tomber en pâmoison")),
            Map.entry("Coûter les yeux de la tête", List.of("coûter une fortune", "être hors de prix", "coûter très cher")),
            Map.entry("Rester de marbre", List.of("rester impassible", "ne pas broncher", "garder son sang-froid")),
            Map.entry("Faire chou blanc", List.of("échouer", "rentrer bredouille", "ne rien obtenir")),
            Map.entry("Mettre de l'eau dans son vin", List.of("faire des concessions", "modérer ses exigences", "assouplir sa position")),
            Map.entry("En avoir marre", List.of("en avoir assez", "être saturé", "en avoir plein le dos")),
            Map.entry("Il n'y a pas de fumée sans feu", List.of("il y a toujours un fond de vérité", "toute rumeur a une origine"))
    );

    @Override
    public void run(ApplicationArguments args) {
        if (cards.count() > 0) {
            return;
        }
        for (Seed seed : SEEDS) {
            AnkiCard card = new AnkiCard();
            card.setFront(seed.front());
            card.setBack(seed.back());
            card.setExplanation(EXPLANATIONS.getOrDefault(seed.front(), seed.back()));
            card.setSynonyms(json.write(SYNONYMS.getOrDefault(seed.front(), List.of())));
            card.setExample(seed.example());
            card.setTags(String.join(",", seed.tags()));
            card.setSource("SEED");
            card.setEaseFactor(2.5);
            card.setDueDate(days.today());
            card.setCreatedAt(days.instant());
            cards.save(card);
        }
    }
}
