package io.github.asdru22.fridium.ui;

import com.badlogic.gdx.files.FileHandle;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Language;
import io.github.asdru22.fridium.text.Text;
import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

class EffectTextTest {
    private static void load(Language language) {
        Text.load(new FileHandle(new File("../assets/i18n/strings")), language);
    }

    @Test
    void secondsAreShownUnlessItIsRenewedAllTheTime() {
        load(Language.values()[0]);
        assertEquals("Invisible (2s)", EffectText.named(Effects.INVISIBLE, 1.2f, Txt.HUD_EFFECT_TOOLTIP));
        assertEquals("Invisible 2s", EffectText.named(Effects.INVISIBLE, 1.2f, Txt.WINDOW_EFFECT_TIME));
        assertEquals("Steady aim", EffectText.named(Effects.STEADY_AIM, 0.25f, Txt.HUD_EFFECT_TOOLTIP));
        assertEquals("Steady aim", EffectText.named(Effects.STEADY_AIM, 0.25f, Txt.WINDOW_EFFECT_TIME));
    }

    @Test
    void whatIsStoredIsShownInBothLanguages() {
        for (var language : Language.values()) {
            load(language);
            var text = EffectText.description(Effects.RETALIATION, 12.6f);
            assertTrue(text.contains(" 12.6."), text);
        }
    }

    @Test
    void everyDescriptionNamesOnlyWhatItGets() {
        for (var language : Language.values()) {
            load(language);
            for (var effect : Effects.all()) assertFalse(EffectText.description(effect, 1).contains("{"), effect.id());
        }
    }
}
