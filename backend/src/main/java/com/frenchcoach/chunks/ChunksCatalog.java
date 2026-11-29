package com.frenchcoach.chunks;

import java.util.ArrayList;
import java.util.List;

public final class ChunksCatalog {

    public record Seed(String text, String meaning, String register, String example) {
    }

    private ChunksCatalog() {
    }

    private static final List<Seed> ARGOT = List.of(
            new Seed("C'est chaud", "C'est difficile, délicat.", "ARGOT",
                    "Le dossier est chaud, on doit rendre la réponse demain."),
            new Seed("Être à la bourre", "Être en retard.", "ARGOT",
                    "Désolé, je suis à la bourre, j'arrive dans cinq minutes."),
            new Seed("Bosser", "Travailler.", "ARGOT",
                    "Je bosse sur un nouveau projet depuis janvier."),
            new Seed("Une galère", "Une situation pénible, compliquée.", "ARGOT",
                    "Trouver un logement à Paris, quelle galère !"),
            new Seed("Kiffer", "Aimer beaucoup, prendre du plaisir.", "ARGOT",
                    "Je kiffe ce film, je l'ai déjà vu trois fois."),
            new Seed("Le fric", "L'argent.", "ARGOT",
                    "Il gagne du fric, mais il n'a pas le temps d'en profiter."),
            new Seed("Un truc de fou", "Quelque chose d'incroyable.", "ARGOT",
                    "Son discours d'hier, c'était un truc de fou."),
            new Seed("Grave", "Tout à fait, absolument (marque d'accord).", "ARGOT",
                    "— Tu trouves que c'est injuste ? — Grave."),
            new Seed("Se planter", "Se tromper, échouer.", "ARGOT",
                    "Je me suis planté dans les calculs, il faut tout refaire."),
            new Seed("Faire le buzz", "Attirer massivement l'attention.", "ARGOT",
                    "La vidéo a fait le buzz en une seule nuit."),
            new Seed("Avoir le seum", "Être déçu, frustré, amer.", "ARGOT",
                    "Il a le seum d'avoir raté son train de peu."),
            new Seed("Mettre un vent", "Ignorer volontairement quelqu'un.", "ARGOT",
                    "Elle m'a mis un vent à la soirée, sans même un regard.")
    );

    private static final List<Seed> NEUTRE = List.of(
            new Seed("Il y a du pour et du contre", "Il y a des avantages et des inconvénients.", "NEUTRE",
                    "Il y a du pour et du contre, mais la réforme mérite d'être testée."),
            new Seed("Entrer en vigueur", "Commencer à s'appliquer (loi, règlement).", "NEUTRE",
                    "La nouvelle règle entre en vigueur au 1er janvier."),
            new Seed("Faire face à", "Affronter, gérer une difficulté.", "NEUTRE",
                    "Les communes doivent faire face à une hausse des coûts."),
            new Seed("Mettre en place", "Installer, organiser.", "NEUTRE",
                    "L'entreprise a mis en place un dispositif d'accompagnement."),
            new Seed("Prendre en compte", "Considérer, intégrer dans le raisonnement.", "NEUTRE",
                    "Le rapport prend en compte les inégalités territoriales."),
            new Seed("Au quotidien", "Dans la vie de tous les jours.", "NEUTRE",
                    "Cette mesure change le quotidien des usagers."),
            new Seed("À première vue", "De prime abord, sans analyse approfondie.", "NEUTRE",
                    "À première vue, la solution semble simple."),
            new Seed("En fin de compte", "Finalement, tout bien considéré.", "NEUTRE",
                    "En fin de compte, le compromis a été accepté."),
            new Seed("Poser problème", "Créer une difficulté.", "NEUTRE",
                    "Le financement du projet pose problème."),
            new Seed("Faire la différence", "Être décisif, changer la situation.", "NEUTRE",
                    "Un accompagnement personnalisé fait la différence."),
            new Seed("Un point de bascule", "Un moment de changement décisif.", "NEUTRE",
                    "Cette décision marque un point de bascule dans le débat."),
            new Seed("Faire ses preuves", "Démontrer sa valeur, son efficacité.", "NEUTRE",
                    "La technologie doit encore faire ses preuves à grande échelle.")
    );

    private static final List<Seed> SOUTENU = List.of(
            new Seed("Force est de constater que", "On doit reconnaître que.", "SOUTENU",
                    "Force est de constater que les inégalités persistent."),
            new Seed("Il convient de souligner que", "Il faut mettre en évidence que.", "SOUTENU",
                    "Il convient de souligner que la mesure reste expérimentale."),
            new Seed("Dans la mesure où", "Étant donné que, puisque.", "SOUTENU",
                    "La réforme est légitime dans la mesure où elle protège les plus fragiles."),
            new Seed("Nonobstant", "Malgré, néanmoins.", "SOUTENU",
                    "Nonobstant ces réserves, le projet a été adopté."),
            new Seed("À l'aune de", "Au regard de, comparé à.", "SOUTENU",
                    "À l'aune des résultats, la stratégie mérite d'être revue."),
            new Seed("S'inscrire dans", "Faire partie de, relever de.", "SOUTENU",
                    "Cette initiative s'inscrit dans une politique plus large."),
            new Seed("S'avérer", "Se révéler, se confirmer.", "SOUTENU",
                    "La solution s'avère plus complexe que prévu."),
            new Seed("Prévaloir", "L'emporter, dominer.", "SOUTENU",
                    "Le principe de précaution doit prévaloir en l'absence de certitudes."),
            new Seed("Entériner", "Valider officiellement, approuver.", "SOUTENU",
                    "Le conseil a entériné la décision à l'unanimité."),
            new Seed("Une pierre angulaire", "Un élément essentiel, fondamental.", "SOUTENU",
                    "L'éducation est la pierre angulaire de toute politique sociale."),
            new Seed("À maints égards", "À bien des points de vue.", "SOUTENU",
                    "À maints égards, ce rapport ressemble au précédent."),
            new Seed("Partant de là", "En partant de ce constat.", "SOUTENU",
                    "Partant de là, on comprend mieux les réticences des habitants.")
    );

    static List<Seed> daily(long epochDay) {
        List<Seed> result = new ArrayList<>();
        int start = Math.floorMod(epochDay * 4, 12);
        addFour(result, ARGOT, start);
        addFour(result, NEUTRE, start + 2);
        addFour(result, SOUTENU, start + 4);
        return result;
    }

    private static void addFour(List<Seed> result, List<Seed> pool, int start) {
        for (int i = 0; i < 4; i++) {
            result.add(pool.get(Math.floorMod(start + i, pool.size())));
        }
    }

    public static List<Seed> all() {
        List<Seed> all = new ArrayList<>();
        all.addAll(ARGOT);
        all.addAll(NEUTRE);
        all.addAll(SOUTENU);
        return all;
    }
}
