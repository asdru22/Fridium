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
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.stats.Stat;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Builds an {@link EnemyDef}, started by {@link EnemyDef#builder}. {@link #look} and {@link #sounds} must be set; the
 * rest default to an enemy of level 1 with melee hits that stays put, never strikes, cannot hop, drops nothing, gives no XP, starts with
 * no effects, faces down-left, has no ability, can be killed, is no boss and is drawn as large as its strip. Stats it names none of start at 0.
 */
final class EnemyBuilder {
    private final String id;
    private SpriteRef look;
    private final Map<Stat, Double> stats = new EnumMap<>(Stat.class);
    private int level = 1;
    private Hit.Kind attackKind = Hit.Kind.MELEE;
    private ActorSounds sounds;
    private EnemyDef.Chase chase;
    private Strike strike;
    private EnemyDef.Hop hop;
    private LootTable loot;
    private XpDrop xp = XpDrop.NONE;
    private CoinDrop coins = CoinDrop.NONE;
    private final Map<EffectDef, Float> effects = new LinkedHashMap<>();
    private FacingComponent.Direction facing = FacingComponent.Direction.DOWN_LEFT;
    private MobAbility ability;
    private Float refill;
    private boolean boss;
    private float scale = 1;

    EnemyBuilder(String id) {
        this.id = id;
    }

    EnemyBuilder look(SpriteRef look) {
        this.look = look;
        return this;
    }

    /**
     * Sets the base value of {@code stat}.
     */
    EnemyBuilder stat(Stat stat, double value) {
        stats.put(stat, value);
        return this;
    }

    EnemyBuilder level(int level) {
        this.level = level;
        return this;
    }

    EnemyBuilder attackKind(Hit.Kind attackKind) {
        this.attackKind = attackKind;
        return this;
    }

    EnemyBuilder sounds(ActorSounds sounds) {
        this.sounds = sounds;
        return this;
    }

    EnemyBuilder chase(EnemyDef.Chase chase) {
        this.chase = chase;
        return this;
    }

    EnemyBuilder strike(Strike strike) {
        this.strike = strike;
        return this;
    }

    EnemyBuilder hop(EnemyDef.Hop hop) {
        this.hop = hop;
        return this;
    }

    EnemyBuilder loot(LootTable loot) {
        this.loot = loot;
        return this;
    }

    EnemyBuilder xp(XpDrop xp) {
        this.xp = xp;
        return this;
    }

    EnemyBuilder coins(CoinDrop coins) {
        this.coins = coins;
        return this;
    }

    /**
     * Adds {@code effect}, lasting {@code seconds}, to the timed effects it spawns with.
     */
    EnemyBuilder effect(EffectDef effect, float seconds) {
        effects.put(effect, seconds);
        return this;
    }

    EnemyBuilder facing(FacingComponent.Direction facing) {
        this.facing = facing;
        return this;
    }

    EnemyBuilder ability(MobAbility ability) {
        this.ability = ability;
        return this;
    }

    /**
     * Makes it unkillable: its health refills after {@code seconds} without a hit.
     */
    EnemyBuilder refill(float seconds) {
        this.refill = seconds;
        return this;
    }

    /**
     * Makes it a boss. Its name is the bundle's {@code enemy.<id>.name}.
     */
    EnemyBuilder boss() {
        this.boss = true;
        return this;
    }

    /**
     * Draws it {@code scale} times the size of its strip.
     */
    EnemyBuilder scale(float scale) {
        this.scale = scale;
        return this;
    }

    /**
     * The enemy, registered in {@link Enemies}: only call it for a constant there.
     *
     * @throws NullPointerException if the look or the sounds are missing
     */
    EnemyDef register() {
        Objects.requireNonNull(look, id + ": no look");
        Objects.requireNonNull(sounds, id + ": no sounds");
        return Enemies.REGISTRY.register(new EnemyDef(id, look, new BaseStats(stats), level, attackKind, sounds, chase,
            strike, hop, loot, xp, coins, Map.copyOf(effects), facing, ability, refill, boss,
            scale));
    }
}
