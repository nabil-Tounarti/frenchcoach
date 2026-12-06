package com.frenchcoach.common.correction;

import com.frenchcoach.common.model.CorrectionDto;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FrenchCorrectorTest {

    private final FrenchCorrector corrector = new FrenchCorrector();

    @Test
    void fixesContractions() {
        FrenchCorrector.Analysis analysis = corrector.analyze("Je vais à le marché et je parle à les voisins.");

        assertThat(analysis.correctedText()).isEqualTo("Je vais au marché et je parle aux voisins.");
        assertThat(analysis.corrections()).hasSize(2);
    }

    @Test
    void fixesCommonSpellingMistakes() {
        FrenchCorrector.Analysis analysis = corrector.analyze("Je suis parmis les premiers, malgrès la pluie.");

        assertThat(analysis.correctedText()).contains("parmi").contains("malgré");
        assertThat(analysis.corrections()).hasSize(2);
    }

    @Test
    void registerRulesOnlyApplyInFormalMode() {
        String text = "Du coup, par contre, c'est compliqué.";

        assertThat(corrector.analyze(text, false).corrections()).isEmpty();
        assertThat(corrector.analyze(text, true).corrections()).hasSize(2);
    }

    @Test
    void fixesPluralAgreementAndAccentsWithExpandedGroups() {
        FrenchCorrector.Analysis analysis = corrector.analyze(
                "les jeune ne lise plus les journaux ils preferent les reseaux sociaux");

        assertThat(analysis.correctedText())
                .isEqualTo("les jeunes ne lisent plus les journaux ils préfèrent les réseaux sociaux");
        assertThat(analysis.corrections())
                .extracting(CorrectionDto::corrected)
                .contains("les jeunes", "les jeunes ne lisent", "préfèrent", "réseaux");
    }

    @Test
    void leavesCorrectTextUntouched() {
        String text = "Je pense que cette solution est intéressante, même si elle reste fragile.";

        FrenchCorrector.Analysis analysis = corrector.analyze(text, true);

        assertThat(analysis.corrections()).isEmpty();
        assertThat(analysis.correctedText()).isEqualTo(text);
    }
}
