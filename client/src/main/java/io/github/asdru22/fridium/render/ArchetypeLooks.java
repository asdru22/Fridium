package io.github.asdru22.fridium.render;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.content.skills.ArcherSkills;
import io.github.asdru22.fridium.content.skills.Archetype;
import io.github.asdru22.fridium.content.skills.PaladinSkills;

import java.util.Map;

/**
 * The tint of each archetype's region in the skill tree, so content holds no colours. No two of one hero share a tint,
 * or their regions could not be told apart. Never change one in place.
 */
public final class ArchetypeLooks {
    private static final Color RED = new Color(0.75f, 0.22f, 0.17f, 0.22f);
    private static final Color GREEN = new Color(0.12f, 0.6f, 0.3f, 0.22f);
    private static final Color BLUE = new Color(0.15f, 0.4f, 0.75f, 0.25f);

    private static final Map<Archetype, Color> TINTS = Map.of(
        PaladinSkills.VANGUARD, RED,
        PaladinSkills.WARDEN, GREEN,
        PaladinSkills.BULWARK, BLUE,
        ArcherSkills.TRAPPER, GREEN,
        ArcherSkills.SKIRMISHER, BLUE,
        ArcherSkills.DEADEYE, RED);

    private ArchetypeLooks() {
    }

    public static Color tint(Archetype archetype) {
        return TINTS.get(archetype);
    }
}
