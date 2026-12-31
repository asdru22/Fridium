package io.github.asdru22.fridium.content.enemies;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.Strike;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.content.ActorSounds;
import io.github.asdru22.fridium.content.BaseStats;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.content.loot.CoinDrop;
import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.content.progression.XpDrop;
import io.github.asdru22.fridium.physics.Hitbox;
import io.github.asdru22.fridium.sprites.SpriteRef;

import java.util.Map;

/**
 * A kind of enemy, usually one that chases the nearest foe and strikes: data only, built into an entity by
 * {@link io.github.asdru22.fridium.entities.EnemySpawner}.
 *
 * @param id         name the server sends so clients find this def again, unique among enemies
 * @param look       the strip of {@code characters/} clients draw it with
 * @param stats      stats it spawns with
 * @param attackKind kind of hit its strike lands
 * @param sounds     what it sounds like in a fight; the same for all that share a look
 * @param chase      how it walks after players; null for one that stays put, which no hit knocks back
 * @param strike     how it attacks them; null for one that never does
 * @param hop        how it gets up steps; heroes must jump. Null for one that cannot
 * @param loot       what it drops for every player when it dies, rolled for each separately; null for nothing
 * @param xp         XP it gives when it dies, rolled once and split evenly among the players who hit it
 * @param coins      coins it drops for every player when it dies, rolled for each separately
 * @param effects    timed effects it spawns with, and seconds each lasts
 * @param facing     way it looks as it spawns, kept by one that stays put
 * @param ability    what it also does, against a party of two or more, or always if it is a boss or the
 *                   ability is one for a {@link MobAbility#alone lone} player too; null for nothing
 * @param refill     if not null it cannot be killed: seconds without a hit after which its health refills
 * @param boss       whether it is a boss: it uses its ability against one player too, nothing pushes it, everyone sees its
 *                   health at the top of the window, and the chests of its room stay shut while it lives
 * @param scale      times the size of its strip it is drawn at, and of its {@link io.github.asdru22.fridium.physics.Hitbox}: a large one
 *                   is hit from farther away and higher up, and strikes from higher up. How it fits through gaps does
 *                   not change with it yet
 */
public record EnemyDef(String id,
                       SpriteRef look,
                       BaseStats stats,
                       Hit.Kind attackKind,
                       ActorSounds sounds,
                       Chase chase,
                       Strike strike,
                       Hop hop,
                       LootTable loot,
                       XpDrop xp,
                       CoinDrop coins,
                       Map<EffectDef, Float> effects,
                       FacingComponent.Direction facing,
                       MobAbility ability,
                       Float refill,
                       boolean boss,
                       float scale
) {
    /**
     * Starts an enemy with {@code id}; it registers itself in {@link Enemies} when its builder's
     * {@link EnemyBuilder#register} is called.
     */
    static EnemyBuilder builder(String id) {
        return new EnemyBuilder(id);
    }

    /**
     * Its body: as much larger than others' as it is drawn.
     */
    public Hitbox hitbox() {
        return Hitbox.ACTOR.scaled(scale);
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

        /**
         * This chase, with a hit keeping it angry {@code seconds}.
         */
        public Chase aggroFor(float seconds) {
            return new Chase(speed, aggroRange, loseRange, stopDistance, seconds, roamRadius);
        }

        /**
         * This chase, wandering within {@code radius} tiles of its spawn point while it has nobody to chase.
         */
        public Chase roaming(float radius) {
            return new Chase(speed, aggroRange, loseRange, stopDistance, aggroSeconds, radius);
        }
    }

    /**
     * @param speed   upward speed of a hop in tiles per second
     * @param maxStep highest step it gets up, in blocks
     */
    public record Hop(float speed, float maxStep) {
    }
}
