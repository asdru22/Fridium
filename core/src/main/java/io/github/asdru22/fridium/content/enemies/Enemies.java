package io.github.asdru22.fridium.content.enemies;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every enemy in the game. Add a new one here to make it known to both server and clients.
 */
public final class Enemies {
    private static final Map<String, EnemyDef> BY_ID = new LinkedHashMap<>();

    /**
     * Slower than the player, so they can be outrun: it notices a player at 7 tiles and gives up past 9. Strikes within
     * 1.4 tiles after a 0.3 s wind-up, at most every 1.2 s. Hops a full block, where heroes must jump; the hop peaks
     * about 1.35 blocks up under a hero's gravity.
     */
    public static final EnemyDef ORC = register(new EnemyDef("orc", Sprites.CHARACTERS_ORC,
        Map.of(Stat.MAX_HEALTH, 50.0, Stat.DAMAGE, 8.0, Stat.DEFENSE, 5.0), 1, Hit.Kind.MELEE,
        new EnemyDef.Chase(2.5f, 7, 9, 0.8f),
        new EnemyDef.Strike(1.4f, 0.3f, 1.2f, 0.3f),
        new EnemyDef.Hop(9, 1), LootTables.ORC,
        Map.of(Effects.STRENGTH, 600f)));

    private Enemies() {
    }

    private static EnemyDef register(EnemyDef def) {
        if (BY_ID.put(def.id(), def) != null) throw new IllegalStateException("Duplicate enemy id " + def.id());
        return def;
    }

    /**
     * The enemy the server called {@code id}.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static EnemyDef byId(String id) {
        var def = BY_ID.get(id);
        if (def == null) throw new IllegalArgumentException("Unknown enemy " + id);
        return def;
    }

    public static Collection<EnemyDef> all() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }
}
