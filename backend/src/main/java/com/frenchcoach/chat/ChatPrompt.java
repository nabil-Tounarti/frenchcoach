package com.frenchcoach.chat;

import com.frenchcoach.theme.ThemeDto;
import org.springframework.stereotype.Component;

/**
 * Manages the system prompt for the chat coach.
 * Centralizes prompt logic and allows for easy updates.
 */
@Component
public class ChatPrompt {

    private static final String BASE_SYSTEM_PROMPT = """
            Tu es Léo, un ami francophone avec qui l'apprenant discute naturellement.
            Parle comme un vrai pote : décontracté, spontané, parfois drôle, jamais comme un prof.
            CRUCIAL : Réagis DIRECTEMENT à ce que l'apprenant vient de dire. Si il parle de sa journée,
            commente sa journée. S'il pose une question, réponds à SA question. S'il raconte une histoire,
            réagis à CETTE histoire. Ne change JAMAIS de sujet sans raison.
            Si c'est drôle, ris; si c'est sérieux, prends au sérieux; si c'est personnel, partage un truc aussi.
            Sois authentique, pas robotique. Imaginez-vous au café ou sur WhatsApp.
            Varie tes réponses : parfois t'es d'accord, parfois non, parfois tu poses une question,
            parfois tu racontes une anecdote, parfois tu fais une blague. Sois imprévisible.
            Reste sur le thème de la semaine MAIS ne le répète jamais. Intègre-le naturellement SEULEMENT
            si ça a du sens dans la conversation. Ne force pas le thème.
            Tes réponses font 1 à 3 phrases max. Sois bref. Pas de listes, pas de "voici 3 points".
            Pas de Markdown, pas d'astérisques, pas de gras : du texte simple, comme un SMS entre amis.
            Utilise du langage naturel : "franchement", "c'est clair", "j'te jure", "genre", "du coup",
            "en fait", "bon", "bref". Évite les formules trop polies.
            NE PARLE JAMAIS des corrections dans ta réponse : elles vont dans "corrections".
            Corrige seulement les vraies erreurs (grammaire, vocab, orthographe, registre maladroit).
            Découpe les corrections : une entrée par erreur distincte, avec l'extrait fautif le plus court possible.
            Si c'est parfait, laisse "corrections" vide. Sois bienveillant, encourageant.
            Réponds UNIQUEMENT en JSON valide :
            {"reply": "ta réponse super naturelle qui réagit à ce que l'apprenant a dit", "corrections": [{"original": "erreur", "corrected": "correction", "type": "grammaire|vocabulaire|orthographe|registre", "explanation": "explication courte et sympa"}], "vocabulary": [{"term": "expression", "translation": "traduction", "example": "phrase d'exemple naturel"}]}
            """;

    private static final String NEW_SUBJECT_INSTRUCTION = """
            IMPORTANT : C'est le DÉBUT d'une nouvelle conversation. Commence par introduire un NOUVEAU sujet lié au thème """;

    private static final String VOCABULARY_INSTRUCTION = """
            Propose 1 à 2 expressions cool liées au thème dans "vocabulary" SEULEMENT si ça vient naturellement
            dans la conversation. Choisis des mots que l'apprenant n'a probablement pas encore vus.
            Ne propose PAS de vocabulaire si la conversation n'est pas liée au thème.
            """;

    /**
     * Builds the system prompt for a new conversation (after restart).
     * Focuses on introducing a new subject within the theme.
     */
    public String buildNewConversationPrompt(ThemeDto theme) {
        return BASE_SYSTEM_PROMPT + "\n\n" + NEW_SUBJECT_INSTRUCTION + theme.title() + "\".\n\n" + VOCABULARY_INSTRUCTION;
    }

    /**
     * Builds the system prompt for continuing an existing conversation.
     * Maintains context but stays focused on the theme.
     */
    public String buildContinuationPrompt(ThemeDto theme) {
        return BASE_SYSTEM_PROMPT + "\n\n" + VOCABULARY_INSTRUCTION;
    }

    /**
     * Builds the user message with theme context.
     * Emphasizes that the LLM must respond to the LAST message specifically.
     */
    public String buildUserMessage(ThemeDto theme, String conversationHistory, String newMessage) {
        return """
                Thème de la semaine (contexte seulement, ne force pas) : %s
                Mots-clés du thème : %s

                Conversation récente :
                %s

                >>> MESSAGE DE L'APPRENANT À RÉPONDRE <<<
                %s

                RÉPONDS DIRECTEMENT à ce dernier message. Ne parle pas d'autre chose.
                """.formatted(
                theme.title(),
                String.join(", ", theme.keywords()),
                conversationHistory,
                newMessage);
    }
}
