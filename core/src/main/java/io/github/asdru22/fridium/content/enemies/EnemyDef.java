package io.github.asdru22.fridium.content.enemies;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.Strike;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.content.loot.CoinDrop;
import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.content.progression.XpDrop;
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Map;

/**
 * A kind of enemy, usually one that chases the nearest foe and strikes: data only, built into an entity by
 * {@link io.github.asdru22.fridium.entities.EnemySpawner}.
 *
 * @param id         name the server sends so clients find this def again, unique among enemies
 * @param look       the strip of {@code characters/} clients draw it with
 * @param stats      stats it spawns with
 * @param level      level shown over its health bar
 * @param attackKind kind of hit its strike lands
 * @param chase      how it walks after players; null for one that stays put, which no hit knocks back
 * @param strike     how it attacks them; null for one that never does
 * @param hop        how it gets up steps; heroes must jump. Null for one that cannot
 * @param loot       what it drops for every player when it dies, rolled for each separately; null for nothing
 * @param xp         XP it gives when it dies, rolled once and split among players by the share of its health each took
 * @param coins      coins it drops for every player when it dies, rolled for each separately
 * @param effects    timed effects it spawns with, and seconds each lasts
 * @param facing     way it looks as it spawns, kept by one that stays put
 * @param refill     if not null it cannot be killed: seconds without a hit after which its health refills
 */
public record EnemyDef(String id,
                       SpriteRef look,
                       Map<Stat, Double> stats,
                       int level,
                       Hit.Kind attackKind,
                       Chase chase,
                       Strike strike,
                       Hop hop,
                       LootTable loot,
                       XpDrop xp,
                       CoinDrop coins,
                       Map<EffectDef, Float> effects,
                       FacingComponent.Direction facing,
                       Float refill
) {
    /**
     * An enemy that registers itself in {@link Enemies}, so only call it for a constant there.
     */
    static EnemyDef of(String id,
                       SpriteRef look,
                       Map<Stat, Double> stats,
                       int level,
                       Hit.Kind attackKind,
                       Chase chase,
                       Strike strike,
                       Hop hop,
                       LootTable loot,
                       XpDrop xp,
                       CoinDrop coins,
                       Map<EffectDef, Float> effects,
                       FacingComponent.Direction facing,
                       Float refill
    ) {
        return Enemies.REGISTRY.register(new EnemyDef(id, look, stats, level, attackKind, chase, strike, hop, loot, xp, coins, effects, facing, refill));
    }

    /**
     * @param speed        tiles per second
     * @param aggroRange   tiles within which it notices a player
     * @param loseRange    tiles beyond which it gives up, at least {@code aggroRange}
     * @param stopDistance tiles from the player where it stops
     * @param aggroSeconds seconds a hit keeps it chasing whoever dealt it, however far they go
     * @param roamRadius   tiles around its spawn point it wanders while it has nobody to chase; 0 = stands still
     */
    public record Chase(float speed, float aggroRange, float loseRange, float stopDistance, float aggroSeconds,
                        float roamRadius) {
        /**
         * Seconds a hit keeps a mob angry when its def does not say.
         */
        public static final float AGGRO_SECONDS = 8;

        /**
         * A chaser that stands still until it notices someone, and stays angry {@link #AGGRO_SECONDS} after a hit.
         */
        public Chase(float speed, float aggroRange, float loseRange, float stopDistance) {
            this(speed, aggroRange, loseRange, stopDistance, AGGRO_SECONDS, 0);
        }
    }

    /**
     * @param speed   upward speed of a hop in tiles per second
     * @param maxStep highest step it gets up, in blocks
     */
    public record Hop(float speed, float maxStep) {
    }

    /**
     * A fresh {@link StatsComponent} with {@link #stats}: stats belong to one enemy, so each spawn gets its own.
     */
    public StatsComponent newStats() {
        var result = new StatsComponent();
        stats.forEach(result::with);
        return result;
    }
}
