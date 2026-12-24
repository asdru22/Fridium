package io.github.asdru22.fridium.render;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.content.skills.Archetype;

import java.util.EnumMap;
import java.util.Map;

/**
 * The tint of an archetype's region in the skill tree, by what it does for the party. Never change one in place.
 */
public final class RoleLooks {
    private static final Map<Archetype.Role, Color> TINTS = new EnumMap<>(Map.of(
        Archetype.Role.DAMAGE, new Color(0.75f, 0.22f, 0.17f, 0.22f),
        Archetype.Role.SUPPORT, new Color(0.12f, 0.6f, 0.3f, 0.22f),
        Archetype.Role.TANK, new Color(0.15f, 0.4f, 0.75f, 0.25f)));

    private RoleLooks() {
    }

    public static Color tint(Archetype.Role role) {
        return TINTS.get(role);
    }
}
