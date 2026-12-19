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

/**
 * Every enemy in the game. Add a new one here to make it known to both server and clients.
 */
public final class Enemies {
    /**
     * Declared before the constants: each registers itself here as {@link EnemyBuilder#register} builds it.
     */
    static final Registry<String, EnemyDef> REGISTRY = new Registry<>("enemy", EnemyDef::id);

    /**
     * Slower than the player, so they can be outrun: it notices a player at 7 tiles and gives up past 9, but a hit keeps
     * it after the attacker for 8 s wherever they go. Wanders within 3 tiles of its spawn point meanwhile. Strikes within
     * 1.4 tiles after a 0.3 s wind-up, at most every 1.2 s. Hops a full block, where heroes must jump; the hop peaks
     * about 1.35 blocks up under a hero's gravity. Gives each player 5 to 10 XP and
     * drops each 1 to 4 coins.
     */
    public static final EnemyDef ORC = EnemyDef.builder("orc")
        .look(Sprites.CHARACTERS_ORC)
        .stat(Stat.MAX_HEALTH, 50)
        .stat(Stat.DAMAGE, 8)
        .stat(Stat.DEFENSE, 5)
        .level(1)
        .attackKind(Hit.Kind.MELEE)
        .chase(new EnemyDef.Chase(2.5f, 7, 9, 0.8f).roaming(3))
        .strike(new Strike(1.4f, 0.3f, 1.2f, 0.3f))
        .hop(new EnemyDef.Hop(9, 1))
        .loot(LootTables.ORC)
        .xp(new XpDrop(5, 10))
        .coins(new CoinDrop(1, 4))
        .effect(Effects.STRENGTH, 600)
        .facing(FacingComponent.Direction.DOWN_LEFT)
        .register();

    /**
     * Target practice for the lobby: stands still, never strikes, cannot die and gives nothing. Its health refills after
     * 3 s without a hit.
     */
    public static final EnemyDef DUMMY = EnemyDef.builder("dummy")
        .look(Sprites.CHARACTERS_TRAINING_DUMMY)
        .stat(Stat.MAX_HEALTH, 1000)
        .facing(FacingComponent.Direction.UP_RIGHT)
        .refill(3)
        .register();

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
