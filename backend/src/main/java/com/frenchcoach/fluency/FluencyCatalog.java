package com.frenchcoach.fluency;

import java.util.List;

final class FluencyCatalog {

    record SeedText(String title, String text) {
    }

    private FluencyCatalog() {
    }

    static final List<SeedText> TEXTS = List.of(
            new SeedText("Les machines qui écrivent",
                    """
                    Il y a encore quelques années, demander à un ordinateur de rédiger un article semblait relever de la science-fiction. Aujourd'hui, des millions de personnes utilisent chaque jour des modèles de langage pour résumer un document, traduire un courriel ou préparer une présentation. La prouesse technique est indéniable. Pourtant, derrière l'enthousiasme, une question demeure : que faisons-nous de notre propre pensée lorsque nous déléguons l'écriture ?

                    Les partisans de ces outils insistent sur le gain de temps. Les tâches répétitives disparaissent, les brouillons se multiplient en quelques secondes, et l'on peut explorer plusieurs angles avant de choisir le bon. Pour un étudiant, c'est une bibliothèque infinie ; pour un professionnel, c'est un assistant infatigable. À première vue, refuser cette aide reviendrait à préférer la plume au traitement de texte.

                    Mais l'écriture n'est pas seulement un résultat : c'est un processus. Chercher le mot juste, hésiter entre deux tournures, relire et corriger, tout cela construit une pensée. Si la machine écrit à notre place, nous risquons de perdre cette gymnastique intellectuelle. Le danger n'est pas que l'IA se trompe ; il est que nous ne sachions plus distinguer une réponse plausible d'une réponse vraie.

                    La dépendance est d'autant plus insidieuse qu'elle est confortable. On commence par gagner du temps, puis on ne sait plus commencer sans elle. Les enseignants le constatent déjà : certains élèves produisent des devoirs impeccables dont ils ne comprennent pas un mot. L'outil masque le manque au lieu de le combler.

                    Il ne s'agit pas de diaboliser la technologie, mais de fixer des règles claires. Apprendre à vérifier une source, à reformuler une réponse, à assumer un point de vue : voilà les compétences qui prennent de la valeur. L'IA peut être un partenaire exigeant si nous restons les auteurs. La véritable prouesse, désormais, serait de garder la main.
                    """),
            new SeedText("Le temps des transitions",
                    """
                    Chaque été apporte son lot de records, et chaque record finit par devenir une norme. Canicules, sécheresses, incendies : les mots qui décrivaient autrefois des événements exceptionnels s'installent dans nos conversations ordinaires. Pourtant, l'urgence climatique ne se traduit pas toujours par des décisions à la hauteur. Entre les discours et les actes, l'écart persiste.

                    L'une des raisons est simple : nous raisonnons à court terme. Une rénovation thermique coûte cher aujourd'hui, tandis que ses bénéfices se mesurent sur des décennies. Un billet de train est parfois plus onéreux qu'un vol à bas coût. Les arbitrages individuels se heurtent à des structures collectives qui n'ont pas encore changé. Accuser les citoyens de paresse serait donc injuste ; il faut aussi interroger les infrastructures.

                    Cela ne dispense pas de l'effort personnel. Trier, réduire sa consommation de viande, privilégier les transports en commun : ces gestes comptent, ne serait-ce que parce qu'ils modifient les normes sociales. Mais ils ne suffiront pas sans politiques publiques ambitieuses. La transition écologique ne sera juste que si elle n'abandonne pas les ménages les plus modestes, pour qui la voiture reste souvent indispensable.

                    Le débat oppose fréquemment sobriété et croissance, comme s'il fallait choisir entre renoncement et progrès. Cette opposition est trompeuse. Rénover des bâtiments crée des emplois ; développer les énergies renouvelables réduit la facture ; repenser l'alimentation améliore la santé. La transition n'est pas une punition, c'est un chantier.

                    Encore faut-il accepter une part d'incertitude et de compromis. Aucune solution unique ne résoudra tout. Les villes testeront, se tromperont, ajusteront. Le courage politique consiste à assumer ces tâtonnements plutôt qu'à promettre des miracles. Face au climat, la pire attitude serait de croire qu'il est trop tard pour agir, car c'est précisément cette résignation qui rend l'inaction confortable.
                    """),
            new SeedText("Travailler autrement",
                    """
                    Le télétravail devait tout changer. Libérés des trajets, nous allions gagner du temps, mieux concilier vie professionnelle et vie personnelle, et produire davantage. Cinq ans après sa généralisation, le bilan est plus nuancé. Certains salariés ne reviendraient en arrière pour rien au monde ; d'autres comptent les jours avant de retrouver un bureau.

                    Les avantages sont réels. Supprimer une heure de transport quotidien, c'est récupérer du sommeil, du temps pour soi, parfois de l'argent. Les personnes introverties apprécient le calme ; les parents y trouvent une souplesse précieuse. Les entreprises, elles, économisent des mètres carrés et élargissent leur recrutement au-delà de leur région.

                    Mais le bureau remplissait aussi des fonctions invisibles. C'est là qu'on apprend un métier en observant un collègue, qu'on règle un malentendu en trois minutes autour d'un café, qu'on sent qu'on appartient à un collectif. À distance, ces échanges informels disparaissent. Les réunions se multiplient, souvent pour compenser, et la journée se fragmente.

                    La frontière entre travail et repos devient poreuse. Répondre à un message à vingt-deux heures semble anodin ; recommencer chaque soir finit par épuiser. La déconnexion ne se décrète pas, elle s'organise. Les entreprises qui imposent des règles claires protègent leurs équipes autant qu'elles se protègent elles-mêmes.

                    Le vrai enjeu n'est peut-être pas le lieu, mais le sens. Les jeunes générations le disent sans détour : elles ne veulent pas seulement un salaire, elles veulent comprendre à quoi sert leur travail. Une organisation flexible ne suffit pas si les tâches semblent absurdes. Inversement, un métier exigeant peut être profondément motivant lorsqu'il est reconnu.

                    L'avenir du travail ressemblera sans doute à un hybride, mais l'hybride doit être pensé, pas subi. Il faut décider ensemble de ce qui mérite un déplacement et de ce qui peut se faire à distance. Travailler autrement, ce n'est pas travailler moins ; c'est travailler avec plus de lucidité.
                    """),
            new SeedText("La langue comme terrain de jeu",
                    """
                    Une langue vivante ne se conserve pas sous vitrine. Elle se salit, se transforme, emprunte aux voisins, invente des mots et en oublie d'autres. Le français n'échappe pas à la règle. Chaque génération s'inquiète de sa décadence, et chaque génération se trompe : ce qu'elle prend pour un déclin est souvent une mutation.

                    Les anglicismes cristallisent les inquiétudes. On dénonce le « week-end », le « mail », le « brainstorming », oubliant que le français a toujours emprunté : « alcool », « sucre », « piano » viennent d'ailleurs. Ce qui gêne n'est pas l'emprunt en soi, mais son usage paresseux, lorsqu'un mot français plus précis existait déjà. La nuance est essentielle : enrichir son vocabulaire, ce n'est pas bannir les emprunts, c'est savoir choisir.

                    Les registres, eux aussi, se brouillent. Les messageries instantanées ont inventé une écriture hybride, faite d'abréviations et d'émojis, qui n'est ni tout à fait orale ni tout à fait écrite. Faut-il s'en alarmer ? Sans doute pas, à condition de ne pas confondre les terrains. On ne parle pas à un ami comme on écrit à un employeur, et cette capacité d'adaptation est précisément une compétence de niveau avancé.

                    Le plus intéressant, c'est que la langue offre un espace de jeu infini. Un même sentiment peut se dire de dix manières : « je suis fatigué », « je suis épuisé », « je n'en peux plus », « je suis à bout ». Chaque formulation porte une nuance, une intensité, un rapport au monde. Apprendre une langue, ce n'est donc pas mémoriser des listes ; c'est collectionner des manières de voir.

                    Les puristes voudraient figer la norme ; les innovateurs voudraient tout autoriser. La vérité se trouve entre les deux. Une langue a besoin de règles pour être comprise, et de liberté pour rester vivante. Le français de dans cinquante ans sera différent, et c'est normal. Notre rôle n'est pas de le préserver intact, mais de le transmettre avec exigence et curiosité.
                    """)
    );

    static SeedText forDay(long epochDay) {
        return TEXTS.get(Math.floorMod(epochDay, TEXTS.size()));
    }
}
