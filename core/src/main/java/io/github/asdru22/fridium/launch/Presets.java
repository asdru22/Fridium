package io.github.asdru22.fridium.launch;

import io.github.asdru22.fridium.content.items.*;
import io.github.asdru22.fridium.content.progression.LevelCurve;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.server.HeroPreset;
import io.github.asdru22.fridium.server.SkillPick;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Every {@link HeroPreset} by the name {@code -Dfridium.preset} picks it with.
 */
public final class Presets {
    private static final Map<String, HeroPreset> ALL = new LinkedHashMap<>();

    /**
     * For testing: the level cap, every skill with the usual starting points left over, and every item the hero can
     * use.
     */
    public static final HeroPreset MAXED = add("maxed", new HeroPreset(LevelCurve.MAX_LEVEL, 0, 0, SkillPick.ALL,
        100, Stream.of(ArcherWeapons.COOL_BOW, WarriorWeapons.DULL_SWORD, WarriorWeapons.SPEAR, Artefacts.AMULET).map(ItemInstance::plain).toList(), List.of()));
    /**
     * Partway through a game: iron armor and a weapon, coins, and a skill point per level left to spend.
     */
    public static final HeroPreset MID_GAME = add("mid_game", new HeroPreset(10, 0, 250, SkillPick.NONE, 10,
        Stream.of(WarriorWeapons.SPEAR, ArcherWeapons.BOW, Helmets.IRON_HELMET, Chestplates.IRON_CHESTPLATE,
            Boots.IRON_BOOTS).map(ItemInstance::plain).toList(), List.of()));
    /**
     * A basic start with coins to spend.
     */
    public static final HeroPreset RICH = add("rich", new HeroPreset(0, 0, 100_000, SkillPick.NONE, 0, List.of(),
        List.of()));

    private Presets() {
    }

    private static HeroPreset add(String name, HeroPreset preset) {
        if (ALL.put(name, preset) != null) throw new IllegalStateException("Duplicate preset " + name);
        return preset;
    }

    /**
     * Every preset by name, in the order listed here.
     */
    public static Map<String, HeroPreset> all() {
        return Collections.unmodifiableMap(ALL);
    }

    /**
     * The preset called {@code name}.
     *
     * @throws IllegalArgumentException for an unknown name, listing the known ones
     */
    public static HeroPreset get(String name) {
        var preset = ALL.get(name);
        if (preset == null)
            throw new IllegalArgumentException("No preset " + name + ", known: " + String.join(", ", ALL.keySet()));
        return preset;
    }
}
