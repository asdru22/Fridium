package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.CombatRecord;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Launch;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.KegComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.RangedAttackComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.Ability;
import io.github.asdru22.fridium.content.abilities.AbilityUpgrade;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.combat.EffectSystem;
import io.github.asdru22.fridium.systems.combat.HitReactionSystem;
import io.github.asdru22.fridium.systems.combat.HurtingGroundSystem;
import io.github.asdru22.fridium.systems.combat.ProjectileSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Where kegs are tested: 30 by 20 tiles of open floor with a wall along f = {@link #WALL}, the systems that matter to them
 * in the order of a match, and an archer at (10, 10) that aims along f. Whoever takes a hit has health for a lot of them.
 */
public final class KegArena {
    public static final int WALL = 25;
    public static final float FLOOR = Level.FLOOR_H;
    private static final int SIZE_F = 30, SIZE_G = 20;
    private static final float TICK = Network.TICK;

    public final HitResolver hits = new HitResolver(new SplittableRandom(1));
    public final World world = new World();
    public final Entity archer;

    public KegArena() {
        var b = Level.builder(SIZE_F, SIZE_G);
        for (int f = 0; f < SIZE_F; f++)
            for (int g = 0; g < SIZE_G; g++)
                b.column(f, g, f == WALL ? Blocks.stack(Blocks.GRASS, Blocks.WALL, Blocks.WALL) : Blocks.stack(Blocks.GRASS));
        var level = b.build();
        world.addSystem(new ChargeSystem(CombatRecord.NONE)).addSystem(new PhysicsSystem(level))
            .addSystem(new ProjectileSystem(new SplittableRandom(2), level, hits)).addSystem(new KegSystem(level, hits))
            .addSystem(new BeamSystem(level, hits)).addSystem(new HitReactionSystem(level))
            .addSystem(new EffectSystem()).addSystem(new HeavyArrowSystem(level, hits))
            .addSystem(new ArrowRainSystem(level, new SplittableRandom(3))).addSystem(new HurtingGroundSystem(hits))
            .addSystem(new AreaFlashSystem());
        archer = hero(10, 10);
    }

    public Entity actor(Team team, float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, FLOOR))
            .addComponent(HealthComponent.class, new HealthComponent(10000))
            .addComponent(StatsComponent.class, new StatsComponent().with(Stat.CRIT_CHANCE, -5))
            .addComponent(EffectsComponent.class, new EffectsComponent())
            .addComponent(TeamComponent.class, new TeamComponent(team));
    }

    public Entity foe(float f, float g) {
        return actor(Team.MONSTERS, f, g);
    }

    public Entity hero(float f, float g) {
        var aim = new AimComponent();
        aim.target.set(f + 5, g, Level.FLOOR_H);
        aim.dir.set(1, 0);
        var hero = actor(Team.HEROES, f, g)
            .addComponent(AbilitiesComponent.class, new AbilitiesComponent())
            .addComponent(ManaComponent.class, new ManaComponent(100))
            .addComponent(AimComponent.class, aim)
            .addComponent(RangedAttackComponent.class, new RangedAttackComponent(TestItems.BOW));
        stats(hero).with(Stat.ATTACK_SPEED, 1).with(Stat.PROJECTILE_SPEED, 10).with(Stat.RANGE, 7);
        return hero;
    }

    public void learn(AbilityUpgrade... upgrades) {
        for (var upgrade : upgrades) archer.getComponent(AbilitiesComponent.class).orElseThrow().upgrade(upgrade);
    }

    /**
     * The archer casts {@code ability} at (f, g), and a tick passes.
     */
    public void cast(Ability ability, float f, float g) {
        ability.cast(world, archer, new Vector3(f, g, Level.FLOOR_H));
        world.update(TICK);
    }

    /**
     * An arrow of {@code by} for 1 damage that flies along f from (f, g).
     */
    public ProjectileComponent arrow(Entity by, float f, float g) {
        return ProjectileSpawner.spawn(world, Projectiles.ARROW, by, new Vector3(f, g, FLOOR + Launch.HEIGHT),
                new Vector3(12, 0, 0), new Vector2(1, 0), 0, new Hit(1, false, Hit.Kind.MAGIC))
            .getComponent(ProjectileComponent.class).orElseThrow();
    }

    /**
     * Lets an arrow of the archer strike the keg at {@code keg}; it passes nothing else.
     */
    public void shoot(Vector3 keg) {
        arrow(archer, keg.x - 0.4f, keg.y);
        pass(0.05f);
    }

    public void pass(float seconds) {
        for (int i = 0; i < Math.round(seconds / TICK); i++) world.update(TICK);
    }

    /**
     * Where the kegs stand, those of the first cast first.
     */
    public List<Vector3> kegs() {
        var kegs = new ArrayList<Vector3>();
        world.eachEntity(KegComponent.class, TransformComponent.class, (e, keg, t) -> kegs.add(t.pos));
        return kegs;
    }

    public static StatsComponent stats(Entity e) {
        return e.getComponent(StatsComponent.class).orElseThrow();
    }

    public static Vector3 pos(Entity e) {
        return e.getComponent(TransformComponent.class).orElseThrow().pos;
    }

    /**
     * What {@code e} took since this was last asked.
     */
    public static double lost(Entity e) {
        var health = e.getComponent(HealthComponent.class).orElseThrow();
        double lost = health.max() - health.current();
        health.set(health.max());
        return lost;
    }
}
