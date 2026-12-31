package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.NavGrids;
import io.github.asdru22.fridium.combat.CombatRecord;
import io.github.asdru22.fridium.combat.DashBlow;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitArea;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Launch;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.dashes.Passing;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.combat.upgrades.EternalLight;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.HurtingGroundComponent;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.RangedAttackComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.abilities.HeavyArrowAbility;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.TileChange;
import io.github.asdru22.fridium.content.projectiles.ProjectileDef;
import io.github.asdru22.fridium.content.projectiles.ProjectileStyle;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.level.BlockEvents;
import io.github.asdru22.fridium.level.LevelChanger;
import io.github.asdru22.fridium.level.StruckTiles;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.ability.ArrowRainSystem;
import io.github.asdru22.fridium.systems.ability.BeamSystem;
import io.github.asdru22.fridium.systems.ability.ChargeSystem;
import io.github.asdru22.fridium.systems.ability.DashSystem;
import io.github.asdru22.fridium.systems.ability.HeavyArrowSystem;
import io.github.asdru22.fridium.systems.ability.KegSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A vase at (8, 5) in a field, before a hero at (5, 5) that aims along f: every way it has to hit breaks it.
 */
@ExtendWith(TestItems.class)
class VaseTest {
    private static final float TICK = Network.TICK, FLOOR = Level.FLOOR_H;
    private final Level level = field();
    private final World world = new World();
    private final HitResolver hits;
    private final Entity hero;
    private final LevelChanger changer;
    private int coins;

    VaseTest() {
        var struck = new StruckTiles(level);
        changer = new LevelChanger(level, new NavGrids(level), change -> struck.changed(change.f(), change.g()));
        hits = new HitResolver(new SplittableRandom(1), CombatRecord.NONE,
            new BlockEvents(level, changer, struck, () -> 0, (drop, at) -> coins++), level);
        world.addSystem(new ChargeSystem(CombatRecord.NONE)).addSystem(new DashSystem(level, hits))
            .addSystem(new PhysicsSystem(level)).addSystem(new ProjectileSystem(new SplittableRandom(2), level, hits))
            .addSystem(new KegSystem(level, hits)).addSystem(new BeamSystem(level, hits))
            .addSystem(new AttackInputSystem(new SplittableRandom(3), hits))
            .addSystem(new HeavyArrowSystem(level, hits)).addSystem(new ArrowRainSystem(level, new SplittableRandom(4)))
            .addSystem(new HurtingGroundSystem(hits));
        var aim = new AimComponent();
        aim.target.set(8, 5, Level.FLOOR_H);
        aim.dir.set(1, 0);
        hero = world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(5, 5, FLOOR))
            .addComponent(VelocityComponent.class, new VelocityComponent())
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(StatsComponent.class, new StatsComponent().with(Stat.ATTACK_SPEED, 1)
                .with(Stat.PROJECTILE_SPEED, 10).with(Stat.RANGE, 7).with(Stat.DAMAGE, 5))
            .addComponent(EffectsComponent.class, new EffectsComponent())
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES))
            .addComponent(AbilitiesComponent.class, new AbilitiesComponent())
            .addComponent(ManaComponent.class, new ManaComponent(100))
            .addComponent(AimComponent.class, aim)
            .addComponent(PlayerComponent.class, new PlayerComponent());
    }

    private static Level field() {
        var b = Level.builder(16, 11);
        for (int f = 0; f < 16; f++) for (int g = 0; g < 11; g++) b.column(f, g, Blocks.stack(Blocks.GRASS));
        return b.column(8, 5, Blocks.stack(Blocks.GRASS, Blocks.VASE)).build();
    }

    private boolean stands() {
        return level.column(8, 5).contains(Blocks.VASE.state());
    }

    private void pass(float seconds) {
        for (int i = 0; i < Math.round(seconds / TICK); i++) world.update(TICK);
    }

    private void assertBroke() {
        assertFalse(stands());
        assertEquals(1, coins);
    }

    private Entity shoot(ProjectileDef def, Entity by, float g) {
        return ProjectileSpawner.spawn(world, def, by, new Vector3(5, g, FLOOR + Launch.HEIGHT), new Vector3(12, 0, 0),
            new Vector2(1, 0), 0, new Hit(1, false, Hit.Kind.RANGED));
    }

    @Test
    void aSwordBreaksItWithinItsReach() {
        var melee = new MeleeAttackComponent(TestItems.SWORD);
        hero.addComponent(MeleeAttackComponent.class, melee);
        hero.getComponent(StatsComponent.class).orElseThrow().with(Stat.RANGE, 1);
        melee.clock.pressed = true;
        world.update(TICK);
        assertTrue(stands(), "too far");
        hero.getComponent(TransformComponent.class).orElseThrow().pos.x = 7.1f;
        pass(2);
        assertTrue(stands(), "nobody swings");
        melee.clock.pressed = true;
        world.update(TICK);
        assertBroke();
    }

    /**
     * It stuck in the side of the vase, so it falls to the floor.
     */
    @Test
    void anArrowBreaksItAndFalls() {
        shoot(Projectiles.ARROW, hero, 5);
        pass(0.5f);
        assertBroke();
        var at = new Vector3[1];
        world.eachEntity(ProjectileComponent.class, TransformComponent.class, (e, p, t) -> at[0] = t.pos);
        assertNotNull(at[0], "it is still there");
        assertTrue(at[0].x < 7.6f, "stopped at the vase: " + at[0]);
        assertEquals(FLOOR, at[0].z, 1e-4);
    }

    @Test
    void anArrowBesideItDoesNot() {
        shoot(Projectiles.ARROW, hero, 6);
        pass(0.5f);
        assertTrue(stands());
    }

    /**
     * It is no wider than a hero, so one shoots past it over its own tile.
     */
    @Test
    void anArrowPastItOnItsTileDoesNot() {
        shoot(Projectiles.ARROW, hero, 5.4f);
        pass(0.5f);
        assertTrue(stands());
    }

    @Test
    void theArrowsOfMobsAndPetsDoNot() {
        var mob = world.spawn().addComponent(TeamComponent.class, new TeamComponent(Team.MONSTERS));
        var pet = world.spawn().addComponent(TeamComponent.class, new TeamComponent(Team.HEROES));
        shoot(Projectiles.ARROW, mob, 5);
        shoot(Projectiles.ARROW, pet, 5);
        pass(0.5f);
        assertTrue(stands());
    }

    @Test
    void aSplashBesideItDoes() {
        world.spawn().addComponent(TransformComponent.class, new TransformComponent(8, 6, FLOOR))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(Team.MONSTERS));
        shoot(Projectiles.ARROW.splash(1), hero, 6);
        pass(0.5f);
        assertBroke();
    }

    @Test
    void whatFliesThroughBlocksDoes() {
        shoot(new ProjectileDef(ProjectileStyle.ARROW, 1, 0, 0, null, false, 0, 0, 0, true), hero, 5);
        pass(0.5f);
        assertBroke();
    }

    @Test
    void aBeamDoes() {
        hero.addComponent(RangedAttackComponent.class, new RangedAttackComponent(TestItems.BOW));
        hero.getComponent(AbilitiesComponent.class).orElseThrow().upgrade(new EternalLight(0.15, 0.2f, 15, 90));
        Abilities.CHARGED_SHOT.cast(world, hero, new Vector3(8, 5, Level.FLOOR_H));
        pass(0.5f);
        assertBroke();
    }

    @Test
    void aHeavyArrowDoes() {
        Abilities.HEAVY_ARROW.cast(world, hero, new Vector3(9, 5, Level.FLOOR_H));
        pass(HeavyArrowAbility.SECONDS - 0.1f);
        assertTrue(stands(), "not before it lands");
        pass(0.2f);
        assertBroke();
    }

    @Test
    void aKegDoesWhenItBlows() {
        Abilities.POWDER_KEG.cast(world, hero, new Vector3(7, 5, Level.FLOOR_H));
        pass(0.2f);
        assertTrue(stands());
        shoot(Projectiles.ARROW, hero, 5);
        pass(1);
        assertBroke();
    }

    @Test
    void aDashIntoItDoes() {
        hero.addComponent(DashComponent.class, new DashComponent(new Vector2(1, 0), 15, 0.2f,
            new Passing(new DashBlow(new Hit(10, false, Hit.Kind.MELEE), 0)), 0));
        pass(0.3f);
        assertBroke();
    }

    /**
     * The wall stands one tile before it and is as high.
     */
    @Test
    void aBlowDoesNotThroughAWallAndGroundThatHurtsDoes() {
        assertTrue(changer.change(world, new TileChange(7, 5, Blocks.stack(Blocks.GRASS, Blocks.WALL))));
        var from = new Vector3(6.4f, 5, FLOOR + 0.5f);
        hits.strikeBlocks(world, hero, HitArea.blow(new Sphere(2)).struck(hits, from));
        assertTrue(stands());
        hits.strikeBlocks(world, hero, HitArea.lying(new Sphere(2)).struck(hits, from));
        assertBroke();
    }

    @Test
    void groundThatHurtsDoesUnlessItIsNoHeros() {
        var hit = new Hit(1, false, Hit.Kind.MAGIC);
        var mob = world.spawn().addComponent(TeamComponent.class, new TeamComponent(Team.MONSTERS));
        world.spawn().addComponent(TransformComponent.class, new TransformComponent(8, 6, FLOOR))
            .addComponent(HurtingGroundComponent.class, new HurtingGroundComponent(mob, hit, new Sphere(1), 1));
        pass(0.2f);
        assertTrue(stands());
        world.spawn().addComponent(TransformComponent.class, new TransformComponent(8, 6, FLOOR))
            .addComponent(HurtingGroundComponent.class, new HurtingGroundComponent(hero, hit, new Sphere(1), 1));
        pass(0.2f);
        assertBroke();
    }
}
