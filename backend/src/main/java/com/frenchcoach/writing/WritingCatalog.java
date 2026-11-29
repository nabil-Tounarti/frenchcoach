package com.frenchcoach.writing;

import java.util.List;

final class WritingCatalog {

    record SeedPrompt(String title, String prompt, List<String> tips) {
    }

    private WritingCatalog() {
    }

    static final List<SeedPrompt> PROMPTS = List.of(
            new SeedPrompt("L'éditorial nuancé",
                    "Rédigez un éditorial de 300 à 400 mots sur le thème de la semaine. Vous défendrez une position claire, mais vous concéderez au moins un argument à la partie adverse avant de conclure. Terminez par une ouverture qui invite au débat.",
                    List.of("Annoncez votre thèse dès la première phrase.",
                            "Utilisez « certes… mais… » ou « il est vrai que… toutefois… » pour nuancer.",
                            "Évitez les formules vagues du type « c'est important ».")),
            new SeedPrompt("La lettre au directeur",
                    "Le thème de la semaine vous concerne directement. Écrivez une lettre formelle de 300 à 400 mots à un responsable (directeur, maire, rédacteur en chef) pour proposer une mesure concrète. Votre lettre doit être courtoise, argumentée et réaliste.",
                    List.of("Respectez la structure : objet, formule d'appel, exposé, proposition, formule de politesse.",
                            "Employez le conditionnel pour les demandes polies.",
                            "Donnez un chiffre ou un exemple précis.")),
            new SeedPrompt("Le dialogue argumenté",
                    "Deux amis discutent du thème de la semaine. Écrivez leur conversation en 300 à 400 mots : chacun défend une position différente, avec des arguments et des exemples. Le dialogue doit rester naturel, mais le vocabulaire doit être précis.",
                    List.of("Variez les verbes de parole : objecter, concéder, insister, s'étonner.",
                            "Donnez à chaque personnage une voix distincte.",
                            "Terminez par un désaccord fertile plutôt qu'un consensus artificiel.")),
            new SeedPrompt("La chronique du quotidien",
                    "Partez d'une scène ordinaire liée au thème de la semaine (une file d'attente, un trajet, une conversation surprise) et transformez-la en chronique de 300 à 400 mots. Décrivez avec précision, puis élargissez le propos.",
                    List.of("Commencez par un détail sensoriel concret.",
                            "Passez du particulier au général avec une transition explicite.",
                            "Terminez par une phrase qui laisse le lecteur penser.")),
            new SeedPrompt("Le discours d'une minute",
                    "Écrivez le texte d'un discours de 300 à 400 mots sur le thème de la semaine, destiné à être prononcé devant un public. Vous devez convaincre, mais sans caricaturer vos adversaires. Travaillez le rythme et les reprises.",
                    List.of("Alternez phrases courtes et phrases longues.",
                            "Utilisez une anaphore (répétition en début de phrase) au moins une fois.",
                            "Adressez-vous directement au public avec « vous ».")),
            new SeedPrompt("L'article de vulgarisation",
                    "Expliquez le thème de la semaine à un ami curieux mais non spécialiste, en 300 à 400 mots. Vous devez être clair sans être simpliste, et donner envie d'aller plus loin.",
                    List.of("Définissez les termes techniques que vous employez.",
                            "Utilisez une comparaison ou une métaphore pour expliquer une idée complexe.",
                            "Terminez par une question que le sujet laisse ouverte.")),
            new SeedPrompt("La critique argumentée",
                    "Choisissez un livre, un film ou une série en lien avec le thème de la semaine et rédigez une critique de 300 à 400 mots. Vous devez décrire l'œuvre, en donner les qualités et les limites, et assumer un jugement personnel.",
                    List.of("Résumez sans raconter la fin.",
                            "Distinguez clairement le récit et votre interprétation.",
                            "Évitez « j'ai bien aimé » : dites ce qui fonctionne et pourquoi.")),
            new SeedPrompt("Le compte rendu de débat",
                    "Un débat sur le thème de la semaine a eu lieu. Rédigez un compte rendu de 300 à 400 mots : présentez les positions en présence, les arguments échangés et les points de désaccord qui subsistent. Restez neutre.",
                    List.of("Utilisez « d'une part… d'autre part… » pour structurer.",
                            "Rapportez les propos sans les déformer.",
                            "Terminez par ce qui reste à trancher.")),
            new SeedPrompt("La réponse à un commentaire",
                    "Un lecteur a publié un commentaire que vous jugez injuste sur le thème de la semaine. Répondez-lui en 300 à 400 mots : corrigez ce qui vous semble faux, reconnaissez ce qui est juste, et proposez une synthèse.",
                    List.of("Commencez par reformuler son propos pour montrer que vous l'avez compris.",
                            "Distinguez les faits et les opinions.",
                            "Gardez un ton ferme mais respectueux.")),
            new SeedPrompt("Le récit personnel",
                    "Racontez une expérience personnelle liée au thème de la semaine en 300 à 400 mots. Le récit doit être vivant, mais il doit aussi déboucher sur une réflexion plus générale.",
                    List.of("Utilisez les temps du récit : passé composé, imparfait, plus-que-parfait.",
                            "Intégrez au moins une phrase au discours indirect.",
                            "Reliez explicitement votre anecdote à un enjeu collectif."))
    );

    static SeedPrompt forDay(long epochDay) {
        return PROMPTS.get(Math.floorMod(epochDay, PROMPTS.size()));
    }
}
