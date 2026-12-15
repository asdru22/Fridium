package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.combat.Team;

import java.util.EnumMap;
import java.util.Map;

/**
 * Client side: how each {@link Team} looks, so friend and foe read apart at a glance: the fill of their health bars.
 */
public final class TeamLooks {
    private static final Map<Team, Color> HEALTH = new EnumMap<>(Team.class);

    static {
        HEALTH.put(Team.HEROES, Palette.ALLY_HEALTH);
        HEALTH.put(Team.MONSTERS, Palette.HEALTH);
        for (var team : Team.values())
            if (!HEALTH.containsKey(team)) throw new IllegalStateException("No health colour for " + team);
    }

    private TeamLooks() {
    }

    /**
     * The fill of a health bar of a member of {@code team}; {@link Palette#HEALTH} for an entity without a team.
     */
    public static Color health(Team team) {
        return team == null ? Palette.HEALTH : HEALTH.get(team);
    }
}
