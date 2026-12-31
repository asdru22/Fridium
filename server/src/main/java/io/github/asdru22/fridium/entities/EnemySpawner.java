package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.combat.spawn.Creature;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.ai.ChaseAIComponent;
import io.github.asdru22.fridium.components.ai.RoamComponent;
import io.github.asdru22.fridium.components.combat.AttackerComponent;
import io.github.asdru22.fridium.components.combat.BossComponent;
import io.github.asdru22.fridium.components.combat.GrownComponent;
import io.github.asdru22.fridium.components.combat.StrikeComponent;
import io.github.asdru22.fridium.components.combat.LevelComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.combat.UnkillableComponent;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.inventory.LootComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.progression.XpDropComponent;
import io.github.asdru22.fridium.components.physics.HopComponent;
import io.github.asdru22.fridium.components.physics.ImmovableComponent;
import io.github.asdru22.fridium.content.enemies.EnemyDef;
import io.github.asdru22.fridium.content.enemies.MobAbility;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.progression.MobGrowth;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Hitbox;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Server side: turns an {@link EnemyDef} into a {@link Team#MONSTERS} enemy on a {@link Creature} body, which chases
 * its nearest foe (or whoever hit it last, {@link AggroComponent}), wanders around its spawn point
 * ({@link RoamComponent}) and strikes if the def says so. Clients add its sprite and health bar.
 */
public final class EnemySpawner {
    private EnemySpawner() {
    }

    public static Entity spawn(World world, EnemyDef def, float f, float g) {
        return spawn(world, def, f, g, MobGrowth.NONE, false);
    }

    /**
     * Spawns {@code def} grown by {@code growth}: with its level, its {@link Stat#MAX_HEALTH}, its {@link Stat#DAMAGE} and the XP it
     * gives, and with its {@link EnemyDef#ability}, if it has one, when {@code abilities} are on, the ability needs no party ({@link MobAbility#alone}) or it is a boss. One that cannot be
     * killed ({@link EnemyDef#refill}) is target practice and stays as defined.
     */
    public static Entity spawn(World world, EnemyDef def, float f, float g, MobGrowth growth,
                               boolean abilities) {
        if (def.refill() != null) growth = MobGrowth.NONE;
        var stats = def.stats().newStats();
        // Bases, before any effect: percent bonuses on them then keep their share at every depth.
        stats.with(Stat.MAX_HEALTH, stats.value(Stat.MAX_HEALTH) * growth.health());
        stats.with(Stat.DAMAGE, stats.value(Stat.DAMAGE) * growth.damage());
        var chase = def.chase();
        // A stat, so effects may change it.
        if (chase != null) stats.with(Stat.MOVE_SPEED, chase.speed());
        var hop = def.hop();
        var effects = new EffectsComponent();
        def.effects().forEach((effect, seconds) -> effects.apply(stats, effect, seconds));
        var enemy = Creature.spawn(world, def.look(), stats, effects, def.facing(),
                f, g, Level.FLOOR_H)
            .addComponent(HitboxComponent.class, new HitboxComponent(Hitbox.ACTOR.scaled(def.scale())))
            .addComponent(TeamComponent.class, new TeamComponent(Team.MONSTERS))
            .addComponent(LevelComponent.class, new LevelComponent(growth.level()))
            .addComponent(XpDropComponent.class, new XpDropComponent(def.xp(), growth.xp()))
            .addComponent(GrownComponent.class, new GrownComponent(growth, abilities))
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.ACTOR, def.look().name(), def.scale()));
        if (hop != null) enemy.addComponent(HopComponent.class, new HopComponent(hop.speed(), hop.maxStep()));
        if (chase != null) {
            var ai = new ChaseAIComponent(chase.speed(), chase.aggroRange(), chase.loseRange(), chase.stopDistance());
            ai.keepsSight = def.strike() != null && def.strike().blow().needsSight();
            enemy.addComponent(ChaseAIComponent.class, ai)
                .addComponent(AggroComponent.class, new AggroComponent(chase.aggroSeconds()));
            if (chase.roamRadius() > 0) enemy.addComponent(RoamComponent.class,
                new RoamComponent(f, g, Level.FLOOR_H, chase.roamRadius()));
        }
        // Nothing pushes a boss either, or steady hits would keep it from ever starting an attack.
        if (chase == null || def.boss()) enemy.addComponent(ImmovableComponent.class, new ImmovableComponent());
        if (def.boss()) enemy.addComponent(BossComponent.class, new BossComponent(def.id()));
        if (def.strike() != null) enemy
            .addComponent(AttackerComponent.class, new AttackerComponent(def.attackKind()))
            .addComponent(StrikeComponent.class, new StrikeComponent(def.strike()));
        if (def.loot() != null) enemy.addComponent(LootComponent.class, new LootComponent(def.loot(), def.coins()));
        if (def.refill() != null)
            enemy.addComponent(UnkillableComponent.class, new UnkillableComponent(def.refill()));
        if (def.ability() != null && (abilities || def.boss() || def.ability().alone())) def.ability().give(enemy);
        return enemy;
    }
}
