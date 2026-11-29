package com.frenchcoach.register;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class RegisterCatalog {

    record Seed(String baseText, String focus, Map<String, String> variations) {
    }

    private RegisterCatalog() {
    }

    static final List<Seed> EXERCISES = List.of(
            new Seed(
                    "Le télétravail s'est imposé dans de nombreuses entreprises. Les salariés apprécient la souplesse, mais regrettent parfois les échanges informels du bureau. Les directions, de leur côté, doivent repenser l'organisation du travail et la confiance accordée aux équipes.",
                    "Le vocabulaire du travail et de la confiance",
                    variations(
                            "Le télétravail, ça a grave pris le dessus dans pas mal de boîtes. Les salariés kiffent la flexibilité, mais ils ont parfois le seum de ne plus traîner avec les collègues. Côté direction, faut revoir l'organisation et arrêter de fliquer les équipes.",
                            "Le télétravail s'est installé dans beaucoup d'entreprises. Les salariés aiment la souplesse, mais ils regrettent parfois les échanges informels au bureau. De leur côté, les directions doivent repenser l'organisation du travail et la confiance accordée aux équipes.",
                            "Le télétravail s'est progressivement institutionnalisé au sein de nombreuses entreprises. Si les salariés en apprécient la flexibilité, ils déplorent néanmoins la raréfaction des échanges informels. Les directions, quant à elles, sont appelées à repenser l'organisation du travail ainsi que le degré de confiance accordé aux équipes."
                    )),
            new Seed(
                    "La ville a décidé de réduire la place de la voiture dans le centre. Les habitants sont partagés : certains se réjouissent de la baisse de la pollution, d'autres craignent de perdre en mobilité. La municipalité promet des alternatives avant de nouvelles restrictions.",
                    "Le vocabulaire de la ville et de la mobilité",
                    variations(
                            "La ville a décidé de virer les bagnoles du centre. Les habitants sont partagés : y en a qui sont trop contents de respirer un peu mieux, d'autres flippent de ne plus pouvoir se déplacer. La mairie jure qu'elle va proposer des solutions avant de serrer la vis.",
                            "La ville a décidé de réduire la place de la voiture dans le centre. Les habitants sont partagés : certains se réjouissent de la baisse de la pollution, d'autres craignent de perdre en mobilité. La municipalité promet des alternatives avant de nouvelles restrictions.",
                            "La municipalité a entrepris de restreindre la circulation automobile au cœur de la ville. Les habitants demeurent partagés : les uns se félicitent de l'amélioration de la qualité de l'air, tandis que les autres redoutent une perte de mobilité. La mairie s'engage à développer des alternatives avant toute nouvelle restriction."
                    )),
            new Seed(
                    "Les librairies indépendantes résistent face aux grandes plateformes. Elles misent sur le conseil personnalisé et les rencontres avec les auteurs. Leur modèle économique reste fragile, mais les lecteurs semblent attachés à ces lieux de proximité.",
                    "Le vocabulaire du commerce et de la culture",
                    variations(
                            "Les petites librairies tiennent bon face aux gros sites. Elles misent tout sur le conseil et les dédicaces avec les auteurs. Leur modèle est un peu chaud, mais les lecteurs kiffent ces lieux du quartier.",
                            "Les librairies indépendantes résistent face aux grandes plateformes. Elles misent sur le conseil personnalisé et les rencontres avec les auteurs. Leur modèle économique reste fragile, mais les lecteurs semblent attachés à ces lieux de proximité.",
                            "Les librairies indépendantes opposent une résistance tenace aux grandes plateformes. Elles privilégient le conseil personnalisé ainsi que les rencontres avec les auteurs. Leur modèle économique demeure fragile ; les lecteurs n'en restent pas moins attachés à ces lieux de proximité."
                    ))
    );

    private static Map<String, String> variations(String argot, String neutre, String soutenu) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("ARGOT", argot);
        map.put("NEUTRE", neutre);
        map.put("SOUTENU", soutenu);
        return map;
    }

    static Seed forDay(long epochDay) {
        return EXERCISES.get(Math.floorMod(epochDay, EXERCISES.size()));
    }
}
