package com.frenchcoach.theme;

import java.time.LocalDate;
import java.time.temporal.WeekFields;
import java.util.List;

/**
 * Curated weekly themes used when the LLM (or the news feeds) are unavailable.
 * They rotate with the ISO week number so the app always has fresh material.
 */
final class ThemeCatalog {

    record SeedArticle(String title, String source, String url, String summary) {
    }

    record SeedTheme(String title, String summary, List<String> keywords, List<SeedArticle> articles) {
    }

    private ThemeCatalog() {
    }

    static final List<SeedTheme> THEMES = List.of(
            new SeedTheme(
                    "Intelligence artificielle : apprendre à vivre avec les machines",
                    "L'IA s'invite dans nos études, nos emplois et nos conversations. Ce thème explore les promesses et les inquiétudes d'une révolution technique qui touche déjà le quotidien. L'objectif : savoir en parler avec nuance, précision et esprit critique.",
                    List.of("une prouesse technologique", "un usage encadré", "la fracture numérique",
                            "un gain de productivité", "une dépendance invisible", "le discernement",
                            "l'intelligence artificielle générative", "un algorithme opaque",
                            "la responsabilité humaine", "une illusion de maîtrise", "le cadre juridique"),
                    List.of(
                            new SeedArticle("L'IA générative bouscule le monde de l'éducation",
                                    "Le Monde", "https://www.lemonde.fr/education/",
                                    "Entre gain de temps et risque de paresse intellectuelle, les enseignants cherchent la bonne posture."),
                            new SeedArticle("Au travail, l'IA redessine les métiers",
                                    "Le Monde", "https://www.lemonde.fr/economie/",
                                    "Les tâches répétitives disparaissent, les compétences relationnelles prennent de la valeur."),
                            new SeedArticle("Peut-on encore distinguer le vrai du faux ?",
                                    "Le Monde", "https://www.lemonde.fr/pixels/",
                                    "Images truquées, voix clonées : la vérification de l'information devient un réflexe citoyen.")
                    )),
            new SeedTheme(
                    "La transition écologique au quotidien",
                    "Le climat n'est plus une abstraction : il transforme nos villes, nos assiettes et nos habitudes. Ce thème invite à dépasser les slogans pour réfléchir aux arbitrages concrets. Comment agir sans se raconter d'histoires ?",
                    List.of("un geste à portée de main", "l'empreinte carbone", "une transition juste",
                            "la sobriété choisie", "un compromis réaliste", "le courage politique",
                            "un arbitrage difficile", "l'adaptation nécessaire", "une énergie renouvelable",
                            "le bilan carbone", "une incitation publique"),
                    List.of(
                            new SeedArticle("Chaleur record : les villes s'adaptent",
                                    "Le Monde", "https://www.lemonde.fr/planete/",
                                    "Îlots de fraîcheur, horaires décalés : les municipalités testent des réponses concrètes."),
                            new SeedArticle("Manger local, vraiment ?",
                                    "Le Monde", "https://www.lemonde.fr/planete/",
                                    "Derrière les étiquettes, la question du transport et de la saisonnalité reste centrale."),
                            new SeedArticle("Le train face à l'avion",
                                    "Le Monde", "https://www.lemonde.fr/economie/",
                                    "Le rail séduit, mais les prix et les correspondances freinent encore les voyageurs.")
                    )),
            new SeedTheme(
                    "Le travail change de forme",
                    "Télétravail, semaine de quatre jours, quête de sens : le rapport au travail se transforme. Ce thème permet de débattre des nouvelles organisations sans opposer caricaturalement liberté et performance. Le vocabulaire du monde professionnel y est central.",
                    List.of("la flexibilité", "un cadre collectif", "la déconnexion",
                            "une charge mentale", "la reconnaissance", "l'équilibre vie pro / vie perso",
                            "le droit à la déconnexion", "une organisation apprenante", "la productivité",
                            "un collectif de travail", "la quête de sens"),
                    List.of(
                            new SeedArticle("Le télétravail a-t-il tenu ses promesses ?",
                                    "Le Monde", "https://www.lemonde.fr/economie/",
                                    "Gain de temps réel, mais frontière poreuse entre vie privée et vie professionnelle."),
                            new SeedArticle("La semaine de quatre jours séduit les PME",
                                    "Le Monde", "https://www.lemonde.fr/economie/",
                                    "Les expérimentations se multiplient, avec des résultats variables selon les métiers."),
                            new SeedArticle("Les jeunes et le sens du travail",
                                    "Le Monde", "https://www.lemonde.fr/societe/",
                                    "Salaires corrects, mais aussi utilité sociale : les priorités évoluent.")
                    )),
            new SeedTheme(
                    "La culture comme respiration",
                    "Livres, cinéma, musique : la culture reste un espace de résistance et de plaisir. Ce thème propose de parler de ce qui nous touche, de défendre un goût et de décrire une œuvre avec précision. Idéal pour travailler le vocabulaire de l'appréciation.",
                    List.of("un coup de cœur", "une œuvre exigeante", "un succès public",
                            "la médiation culturelle", "un parti pris artistique", "une émotion intacte",
                            "un regard singulier", "la création contemporaine", "un accès à la culture",
                            "une critique éclairée", "le bouche-à-oreille"),
                    List.of(
                            new SeedArticle("Les librairies indépendantes résistent",
                                    "Le Monde", "https://www.lemonde.fr/culture/",
                                    "Conseils personnalisés et vie de quartier : un modèle qui trouve son public."),
                            new SeedArticle("Le retour du disque vinyle",
                                    "Le Monde", "https://www.lemonde.fr/culture/",
                                    "L'objet redevient un rituel, au-delà de la simple écoute musicale."),
                            new SeedArticle("Les séries françaises s'exportent",
                                    "Le Monde", "https://www.lemonde.fr/culture/",
                                    "Des récits locaux qui séduisent désormais les plateformes internationales.")
                    )),
            new SeedTheme(
                    "La langue française, terrain de jeu",
                    "Une langue vivante se transforme, emprunte, invente et parfois résiste. Ce thème interroge nos usages : anglicismes, écriture inclusive, registres et accents. Parler de la langue, c'est déjà la pratiquer avec finesse.",
                    List.of("un emprunt lexical", "le registre familier", "une nuance de sens",
                            "la norme et l'usage", "une expression figée", "le plaisir des mots",
                            "la richesse lexicale", "une tournure élégante", "le niveau de langue",
                            "un usage courant", "la prononciation"),
                    List.of(
                            new SeedArticle("Les anglicismes ont-ils envahi le français ?",
                                    "Le Monde", "https://www.lemonde.fr/culture/",
                                    "Entre snobisme et commodité, les emprunts racontent aussi nos modes de vie."),
                            new SeedArticle("Écrire comme on parle : jusqu'où ?",
                                    "Le Monde", "https://www.lemonde.fr/culture/",
                                    "Les messageries brouillent la frontière entre oral et écrit."),
                            new SeedArticle("Ces mots français que le monde nous envie",
                                    "Le Monde", "https://www.lemonde.fr/culture/",
                                    "Flâner, terroir, savoir-faire : des notions difficiles à traduire.")
                    )),
            new SeedTheme(
                    "Habiter la ville autrement",
                    "Bruit, chaleur, prix du logement : la ville concentre les défis du siècle. Ce thème invite à imaginer des solutions concrètes, du vélo aux tiers-lieux. Un bon terrain pour argumenter et proposer.",
                    List.of("la mobilité douce", "un espace partagé", "la mixité sociale",
                            "un aménagement durable", "le cadre de vie", "la concertation",
                            "la qualité de vie", "un service public", "la densité urbaine",
                            "une solution locale", "le lien social"),
                    List.of(
                            new SeedArticle("Le vélo change le visage des centres-villes",
                                    "Le Monde", "https://www.lemonde.fr/societe/",
                                    "Pistes cyclables et stationnements transforment les habitudes de déplacement."),
                            new SeedArticle("Le logement étudiant, casse-tête persistant",
                                    "Le Monde", "https://www.lemonde.fr/societe/",
                                    "Loyers élevés et offre insuffisante poussent les jeunes loin des campus."),
                            new SeedArticle("Les tiers-lieux réinventent le quartier",
                                    "Le Monde", "https://www.lemonde.fr/societe/",
                                    "Ateliers partagés et cafés associatifs recréent du lien social.")
                    )),
            new SeedTheme(
                    "École : transmettre à l'ère du numérique",
                    "Écrans, attention, évaluation : l'école cherche un équilibre entre tradition et innovation. Ce thème permet de discuter d'éducation avec nuance, en s'appuyant sur des exemples concrets.",
                    List.of("la transmission", "l'esprit critique", "une attention fragile",
                            "l'autonomie", "l'évaluation", "l'égalité des chances",
                            "la réussite scolaire", "un cadre bienveillant", "la motivation",
                            "une pratique pédagogique", "le numérique éducatif"),
                    List.of(
                            new SeedArticle("Les écrans à l'école, jusqu'où ?",
                                    "Le Monde", "https://www.lemonde.fr/education/",
                                    "Les études divergent sur les effets réels des outils numériques en classe."),
                            new SeedArticle("Comment évaluer sans décourager ?",
                                    "Le Monde", "https://www.lemonde.fr/education/",
                                    "L'évaluation continue gagne du terrain, mais interroge les enseignants."),
                            new SeedArticle("L'orientation, angle mort du système",
                                    "Le Monde", "https://www.lemonde.fr/education/",
                                    "Trop souvent subie, l'orientation mérite un accompagnement plus précoce.")
                    )),
            new SeedTheme(
                    "Santé mentale : briser le silence",
                    "Le mal-être n'est plus un tabou, mais les mots manquent encore. Ce thème invite à parler de soi et des autres avec justesse, sans dramatiser ni banaliser. Le vocabulaire des émotions y est essentiel.",
                    List.of("mettre des mots", "un mal-être diffus", "la charge émotionnelle",
                            "demander de l'aide", "un accompagnement", "la bienveillance",
                            "la vulnérabilité", "un tabou levé", "la prévention",
                            "un réseau de soutien", "l'écoute active"),
                    List.of(
                            new SeedArticle("Les jeunes parlent enfin de leur santé mentale",
                                    "Le Monde", "https://www.lemonde.fr/societe/",
                                    "Les réseaux sociaux libèrent la parole, mais peuvent aussi l'amplifier."),
                            new SeedArticle("Le burn-out, une réalité collective",
                                    "Le Monde", "https://www.lemonde.fr/economie/",
                                    "Au-delà de l'individu, l'organisation du travail est souvent en cause."),
                            new SeedArticle("La méditation, remède miracle ?",
                                    "Le Monde", "https://www.lemonde.fr/sante/",
                                    "Pratique utile, mais qui ne remplace ni soin ni conditions de vie décentes.")
                    )),
            new SeedTheme(
                    "Manger : du local dans l'assiette",
                    "Circuits courts, saisonnalité, prix : nos choix alimentaires engagent bien plus que notre santé. Ce thème mêle économie, écologie et plaisir, avec un vocabulaire riche à réinvestir.",
                    List.of("un produit de saison", "le circuit court", "une juste rémunération",
                            "le gaspillage alimentaire", "une habitude ancrée", "le pouvoir d'achat",
                            "le commerce équitable", "une filière locale", "le prix juste",
                            "la transparence", "une consommation responsable"),
                    List.of(
                            new SeedArticle("Les marchés de producteurs font de la résistance",
                                    "Le Monde", "https://www.lemonde.fr/planete/",
                                    "La proximité séduit, mais les contraintes logistiques demeurent."),
                            new SeedArticle("Le prix de l'alimentation saine",
                                    "Le Monde", "https://www.lemonde.fr/economie/",
                                    "Manger mieux coûte souvent plus cher, ce qui pose une question sociale."),
                            new SeedArticle("Cuisiner, un acte politique ?",
                                    "Le Monde", "https://www.lemonde.fr/planete/",
                                    "Choisir ses ingrédients devient une manière d'agir au quotidien.")
                    )),
            new SeedTheme(
                    "Information : comment savoir ce qui est vrai ?",
                    "Notifications, algorithmes, rumeurs : l'information circule plus vite que jamais. Ce thème développe l'esprit critique et le vocabulaire de la presse. Il s'agit moins de douter de tout que d'apprendre à vérifier.",
                    List.of("une source fiable", "la vérification des faits", "une rumeur tenace",
                            "le pluralisme", "la ligne éditoriale", "un esprit critique",
                            "la désinformation", "une preuve vérifiable", "le recul critique",
                            "la liberté de la presse", "une nuance essentielle"),
                    List.of(
                            new SeedArticle("Les fausses informations se propagent plus vite",
                                    "Le Monde", "https://www.lemonde.fr/pixels/",
                                    "L'émotion, plus que la véracité, explique la viralité des contenus."),
                            new SeedArticle("Le fact-checking devient un métier",
                                    "Le Monde", "https://www.lemonde.fr/pixels/",
                                    "Des rédactions entières se consacrent à la vérification des déclarations publiques."),
                            new SeedArticle("Les algorithmes choisissent pour nous",
                                    "Le Monde", "https://www.lemonde.fr/pixels/",
                                    "Personnalisation et bulles de filtre questionnent la diversité des points de vue.")
                    ))
    );

    static SeedTheme forDate(LocalDate date) {
        int week = date.get(WeekFields.ISO.weekOfWeekBasedYear());
        return THEMES.get(Math.floorMod(week, THEMES.size()));
    }

    static SeedTheme byIndex(int index) {
        return THEMES.get(Math.floorMod(index, THEMES.size()));
    }
}
