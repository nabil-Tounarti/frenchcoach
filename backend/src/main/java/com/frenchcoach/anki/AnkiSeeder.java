package com.frenchcoach.anki;

import com.frenchcoach.common.DayService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seeds a small deck of high-value B2→C2 cards on first launch so the
 * Anki module is immediately usable.
 */
@Component
public class AnkiSeeder implements ApplicationRunner {

    private final AnkiCardRepository cards;
    private final DayService days;

    public AnkiSeeder(AnkiCardRepository cards, DayService days) {
        this.cards = cards;
        this.days = days;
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

    @Override
    public void run(ApplicationArguments args) {
        if (cards.count() > 0) {
            return;
        }
        for (Seed seed : SEEDS) {
            AnkiCard card = new AnkiCard();
            card.setFront(seed.front());
            card.setBack(seed.back());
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
