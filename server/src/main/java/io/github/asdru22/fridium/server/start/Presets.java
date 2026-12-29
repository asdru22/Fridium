package io.github.asdru22.fridium.server.start;

import io.github.asdru22.fridium.content.items.*;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.progression.LevelCurve;
import io.github.asdru22.fridium.content.skills.Archetype;
import io.github.asdru22.fridium.content.skills.ArcherSkills;
import io.github.asdru22.fridium.content.skills.PaladinSkills;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.progression.LevelRewards;

import java.util.Arrays;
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
     * Item level of a hero partway through a run, and of one far down it.
     */
    private static final int MID = 6, DEEP = 20;

    /**
     * For testing: level 5, every skill it can hold ({@link SkillPick#ALL}) with 100 points left over, the starter weapon
     * worn and a kit of items in the bag, the same for every class, all from deep in a run.
     */
    public static final HeroPreset MAXED = add("maxed", new HeroPreset(5, 0, 0, SkillPick.ALL,
        100, starters(DEEP), Stream.of(ArcherWeapons.SUNPIERCER, PaladinWeapons.DULL_SWORD, PaladinWeapons.SPEAR, Artefacts.CHAMPIONS_AMULET,
            Artefacts.STORM_ORB, Artefacts.MENDING_CHARM, Artefacts.SHIELD_AMULET)
            .map(item -> ItemInstance.plain(item, DEEP)).toList()));
    /**
     * Partway through a game: ironclad armor and a weapon of the depths there, coins, and a skill point per level left
     * to spend.
     */
    public static final HeroPreset MID_GAME = add("mid_game", new HeroPreset(10, 0, 250, SkillPick.NONE, 10,
        Stream.of(PaladinWeapons.SPEAR, ArcherWeapons.BOW, MageWeapons.CROOKED_STAFF, RougeWeapons.DAGGERS,
            Armor.IRONCLAD_HELMET, Armor.IRONCLAD_CHESTPLATE, Armor.IRONCLAD_BOOTS).map(item -> ItemInstance.plain(item, MID)).toList(), List.of()));
    /**
     * A basic start with coins to spend.
     */
    public static final HeroPreset RICH = add("rich", new HeroPreset(0, 0, 100_000, SkillPick.NONE, 0, List.of(),
        List.of()));

    /**
     * A level 30 hero with the pure build of one archetype ({@link SkillPick#archetype}); heroes without that archetype
     * get the level and its points to spend. Each wears its starter weapon as found deep in a run.
     */
    public static final HeroPreset VANGUARD = pure("vanguard", PaladinSkills.VANGUARD);
    public static final HeroPreset WARDEN = pure("warden", PaladinSkills.WARDEN);
    public static final HeroPreset BULWARK = pure("bulwark", PaladinSkills.BULWARK);
    public static final HeroPreset TRAPPER = pure("trapper", ArcherSkills.TRAPPER);
    public static final HeroPreset SKIRMISHER = pure("skirmisher", ArcherSkills.SKIRMISHER);
    public static final HeroPreset DEADEYE = pure("deadeye", ArcherSkills.DEADEYE);

    private Presets() {
    }

    private static HeroPreset pure(String name, Archetype archetype) {
        int points = SkillTrees.START_POINTS + LevelRewards.skillPoints(LevelCurve.MAX_LEVEL);
        return add(name, new HeroPreset(LevelCurve.MAX_LEVEL, 0, 0, SkillPick.archetype(archetype, points), points,
            starters(DEEP), List.of()));
    }

    /**
     * The starter weapon of every class, of {@code level}: a hero wears the one it can use.
     */
    private static List<ItemInstance> starters(int level) {
        return Arrays.stream(HeroClass.values()).map(hero -> ItemInstance.plain(Heroes.of(hero).starterWeapon(), level))
            .toList();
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
