package io.github.asdru22.fridium.content.enemies;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.Strike;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.loot.CoinDrop;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.progression.XpDrop;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Collection;
import java.util.Map;

/**
 * Every enemy in the game. Add a new one here to make it known to both server and clients.
 */
public final class Enemies {
    /**
     * Declared before the constants: each registers itself here as {@link EnemyDef#of} builds it.
     */
    static final Registry<String, EnemyDef> REGISTRY = new Registry<>("enemy", EnemyDef::id);

    /**
     * Slower than the player, so they can be outrun: it notices a player at 7 tiles and gives up past 9, but a hit keeps
     * it after the attacker for 8 s wherever they go. Wanders within 3 tiles of its spawn point meanwhile. Strikes within
     * 1.4 tiles after a 0.3 s wind-up, at most every 1.2 s. Hops a full block, where heroes must jump; the hop peaks
     * about 1.35 blocks up under a hero's gravity. Gives each player 5 to 10 XP and
     * drops each 1 to 4 coins.
     */
    public static final EnemyDef ORC = EnemyDef.of("orc", Sprites.CHARACTERS_ORC,
        Map.of(Stat.MAX_HEALTH, 20050.0, Stat.DAMAGE, 8.0, Stat.DEFENSE, 5.0), 1, Hit.Kind.MELEE,
        new EnemyDef.Chase(2.5f, 7, 9, 0.8f, EnemyDef.Chase.AGGRO_SECONDS, 3),
        new Strike(1.4f, 0.3f, 1.2f, 0.3f),
        new EnemyDef.Hop(9, 1), LootTables.ORC, new XpDrop(5, 10), new CoinDrop(1, 4),
        Map.of(Effects.STRENGTH, 600f), FacingComponent.Direction.DOWN_LEFT, null);

    /**
     * Target practice for the lobby: stands still, never strikes, cannot die and gives nothing. Its health refills after
     * 3 s without a hit.
     */
    public static final EnemyDef DUMMY = EnemyDef.of("dummy", Sprites.CHARACTERS_TRAINING_DUMMY,
        Map.of(Stat.MAX_HEALTH, 1000.0), 1, Hit.Kind.MELEE,
        null, null, null, null, XpDrop.NONE, CoinDrop.NONE, Map.of(), FacingComponent.Direction.UP_RIGHT, 3f);

    private Enemies() {
    }

    /**
     * The enemy the server called {@code id}.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static EnemyDef byId(String id) {
        return REGISTRY.get(id);
    }

    public static Collection<EnemyDef> all() {
        return REGISTRY.all();
    }
}
