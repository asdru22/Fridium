package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.files.FileHandle;
import io.github.asdru22.fridium.content.skills.ArcherSkills;
import io.github.asdru22.fridium.content.skills.Shut;
import io.github.asdru22.fridium.text.Text;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShutTextTest {
    @Test
    void namesWhatIsMissing() {
        Text.load(new FileHandle(new File("../assets/i18n/strings")));
        var totems = List.of(ArcherSkills.SENTRY_TOTEM, ArcherSkills.HEALING_TOTEM);
        assertEquals("Needs: Sentry Totem, Healing Totem", ShutText.of(new Shut.Needs(totems, false)));
        assertEquals("Needs one of: Sentry Totem, Healing Totem", ShutText.of(new Shut.Needs(totems, true)));
        assertEquals("Needs: Light Beam", ShutText.of(new Shut.Ability(ArcherSkills.LIGHT_BEAM)));
        assertEquals("Locked by Sentry Totem", ShutText.of(new Shut.Rival(ArcherSkills.SENTRY_TOTEM)));
        assertEquals("Not enough points", ShutText.of(new Shut.Points(1)));
    }
}
