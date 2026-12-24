package io.github.asdru22.fridium.render;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.combat.Team;

import java.util.EnumMap;
import java.util.Map;

/**
 * Client side: how each {@link Team} looks, so friend and foe read apart at a glance: the fill of their health bars and
 * their dots on the minimap.
 */
public final class TeamLooks {
    private static final Map<Team, Color> HEALTH = new EnumMap<>(Team.class);
    private static final Map<Team, MapMark> MARKS = new EnumMap<>(Team.class);

    static {
        HEALTH.put(Team.HEROES, Palette.ALLY_HEALTH);
        HEALTH.put(Team.MONSTERS, Palette.HEALTH);
        MARKS.put(Team.HEROES, MapMark.PET);
        MARKS.put(Team.MONSTERS, MapMark.MONSTER);
        for (var team : Team.values()) {
            if (!HEALTH.containsKey(team)) throw new IllegalStateException("No health colour for " + team);
            if (!MARKS.containsKey(team)) throw new IllegalStateException("No map mark for " + team);
        }
    }

    private TeamLooks() {
    }

    /**
     * The fill of a health bar of a member of {@code team}; {@link Palette#HEALTH} for an entity without a team.
     */
    public static Color health(Team team) {
        return team == null ? Palette.HEALTH : HEALTH.get(team);
    }

    /**
     * The minimap dot of a creature of {@code team} that is not a hero; {@link MapMark#MONSTER} for one without a team.
     */
    public static MapMark mark(Team team) {
        return team == null ? MapMark.MONSTER : MARKS.get(team);
    }
}
