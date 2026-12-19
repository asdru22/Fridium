package io.github.asdru22.fridium.launch;

import io.github.asdru22.fridium.content.items.*;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.server.HeroPreset;
import io.github.asdru22.fridium.server.SkillPick;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Every {@link HeroPreset} by the name {@code -Dfridium.preset} picks it with.
 */
public final class Presets {
    private static final Map<String, HeroPreset> ALL = new LinkedHashMap<>();

    /**
     * For testing: level 5, every skill it can hold ({@link SkillPick#ALL}) with 100 points left over, the basic weapon
     * worn and a kit of items in the bag, the same for every class.
     */
    public static final HeroPreset MAXED = add("maxed", new HeroPreset(5, 0, 0, SkillPick.ALL,
        100, List.of(), Stream.of(ArcherWeapons.COOL_BOW, PaladinWeapons.DULL_SWORD, PaladinWeapons.SPEAR, Artefacts.AMULET,
            Artefacts.STORM_ORB, Artefacts.MENDING_CHARM, Artefacts.SHIELD_AMULET).map(ItemInstance::plain).toList() ));
    /**
     * Partway through a game: iron armor and a weapon, coins, and a skill point per level left to spend.
     */
    public static final HeroPreset MID_GAME = add("mid_game", new HeroPreset(10, 0, 250, SkillPick.NONE, 10,
        Stream.of(PaladinWeapons.SPEAR, ArcherWeapons.BOW, Helmets.IRON_HELMET, Chestplates.IRON_CHESTPLATE,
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
        return Optional.ofNullable(ALL.get(name)).orElseThrow(() ->
            new IllegalArgumentException("No preset " + name + ", known: " + String.join(", ", ALL.keySet())));
    }
}
