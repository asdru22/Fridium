package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.combat.Aftermath;
import io.github.asdru22.fridium.combat.AttackShape;
import io.github.asdru22.fridium.combat.Combo;
import io.github.asdru22.fridium.combat.DashBlow;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitArea;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.KegCast;
import io.github.asdru22.fridium.combat.Rush;
import io.github.asdru22.fridium.combat.Taunting;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.aftermaths.Pull;
import io.github.asdru22.fridium.combat.aftermaths.Spill;
import io.github.asdru22.fridium.combat.dashes.Landing;
import io.github.asdru22.fridium.combat.dashes.Passing;
import io.github.asdru22.fridium.content.enemies.BullRush;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.combat.upgrades.Bastion;
import io.github.asdru22.fridium.combat.upgrades.ChainReaction;
import io.github.asdru22.fridium.combat.upgrades.Shrapnel;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.BastionComponent;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.ability.HeavyArrowComponent;
import io.github.asdru22.fridium.components.ability.KegComponent;
import io.github.asdru22.fridium.components.ability.SanctuaryComponent;
import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.ai.ChaseAIComponent;
import io.github.asdru22.fridium.components.combat.AftermathComponent;
import io.github.asdru22.fridium.components.combat.AttackerComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.HurtingGroundComponent;
import io.github.asdru22.fridium.components.combat.InvulnerableComponent;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.RushComponent;
import io.github.asdru22.fridium.components.combat.SlowFieldComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.StrikeComponent;
import io.github.asdru22.fridium.components.combat.StruckComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.combat.TrapComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.physics.KnockbackComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.items.ItemBuilder;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.combat.Launch;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.ability.BastionSystem;
import io.github.asdru22.fridium.systems.ability.HeavyArrowSystem;
import io.github.asdru22.fridium.systems.ability.KegSystem;
import io.github.asdru22.fridium.systems.ability.SanctuarySystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.SplittableRandom;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Which attacks a wall stops: each is made twice from the same place at someone in its reach, once on open ground and
 * once with a wall between them. Slams are in {@link SlamSystemTest}, blows at blocks in {@link VaseTest}.
 */
class ThroughWallsTest {
    private static final float TICK = Network.TICK, FLOOR = Level.FLOOR_H;
    private static final HitArea BLOW = HitArea.blow(new Sphere(2.5f));
    private static final Hit HIT = new Hit(10, false, Hit.Kind.MAGIC);

    /**
     * A hero at (6, 5) that aims along f, a foe at (8, 5), and between them what stands along f = 7, if anything.
     */
    private static final class Arena {
        final Level level;
        final World world = new World();
        final HitResolver hits;
        final Entity hero, foe;

        Arena(BlockDef... wall) {
            var stack = new BlockDef[wall.length + 1];
            stack[0] = Blocks.GRASS;
            System.arraycopy(wall, 0, stack, 1, wall.length);
            var b = Level.builder(14, 11);
            for (int f = 0; f < 14; f++) for (int g = 0; g < 11; g++)
                b.column(f, g, f == 7 && g > 0 && g < 10 ? Blocks.stack(stack) : Blocks.stack(Blocks.GRASS));
            level = b.build();
            hits = new HitResolver(new SplittableRandom(1), level);
            hero = actor(Team.HEROES, 6, 5).addComponent(PlayerComponent.class, new PlayerComponent());
            foe = actor(Team.MONSTERS, 8, 5).addComponent(AggroComponent.class, new AggroComponent(8));
        }

        Entity actor(Team team, float f, float g) {
            var aim = new AimComponent();
            aim.dir.set(1, 0);
            return world.spawn()
                .addComponent(TransformComponent.class, new TransformComponent(f, g, FLOOR))
                .addComponent(VelocityComponent.class, new VelocityComponent())
                .addComponent(HealthComponent.class, new HealthComponent(1000))
                .addComponent(StatsComponent.class, new StatsComponent().with(Stat.ATTACK_SPEED, 1)
                    .with(Stat.RANGE, 2.5).with(Stat.DAMAGE, 5).with(Stat.MAX_HEALTH, 1000))
                .addComponent(AttackerComponent.class, new AttackerComponent(Hit.Kind.MELEE))
                .addComponent(EffectsComponent.class, new EffectsComponent())
                .addComponent(PerksComponent.class, new PerksComponent(List.of()))
                .addComponent(AbilitiesComponent.class, new AbilitiesComponent())
                .addComponent(AimComponent.class, aim)
                .addComponent(TeamComponent.class, new TeamComponent(team));
        }

        /**
         * Something without a body of its own, on the ground.
         */
        Entity thing(float f, float g) {
            return world.spawn().addComponent(TransformComponent.class, new TransformComponent(f, g, FLOOR));
        }

        void ticks(int n) {
            for (int i = 0; i < n; i++) world.update(TICK);
        }

        /**
         * Something happens to {@code e} as the hits on it would have it.
         */
        void aftermath(Entity e, Aftermath aftermath) {
            e.getOrAdd(AftermathComponent.class, AftermathComponent::new).add(aftermath);
            world.addSystem(new AftermathSystem(hits));
            ticks(1);
        }
    }

    private static Vector3 pos(Entity e) {
        return e.getComponent(TransformComponent.class).orElseThrow().pos;
    }

    private static Vector3 middle(Entity e) {
        return new Vector3(pos(e)).add(0, 0, 0.5f);
    }

    private static boolean hurt(Entity e) {
        return e.getComponent(HealthComponent.class).orElseThrow().current() < 1000;
    }

    /**
     * Whether {@code attack}, which returns whom it is made at, does what {@code felt} asks: on open ground and behind a
     * wall two blocks high.
     */
    private static void assertStopped(boolean stopped, Function<Arena, Entity> attack, Predicate<Entity> felt) {
        assertTrue(felt.test(attack.apply(new Arena())), "on open ground");
        assertEquals(!stopped, felt.test(attack.apply(new Arena(Blocks.WALL, Blocks.WALL))), "behind a wall");
    }

    private static void assertStopped(Consumer<Arena> attack) {
        assertStopped(true, arena -> {
            attack.accept(arena);
            return arena.foe;
        }, ThroughWallsTest::hurt);
    }

    private static ItemBuilder weapon(Combo combo) {
        return ItemDef.builder("test_reaching").sprite(Sprites.MISSING_ITEM).type(ItemType.SWORD).rarity(Rarity.COMMON)
            .melee(new AttackShape.Arc(110), combo).bonuses(Bonus.flat(Stat.DAMAGE, 1)).value(1);
    }

    private static void swing(Arena arena, ItemDef weapon) {
        var melee = new MeleeAttackComponent(weapon);
        arena.hero.addComponent(MeleeAttackComponent.class, melee);
        melee.clock.pressed = true;
        arena.world.addSystem(new AttackInputSystem(new SplittableRandom(1), arena.hits))
            .addSystem(new FollowUpSystem(new SplittableRandom(1), arena.hits));
        arena.ticks(1);
    }

    @Test
    void aSwingIsUnlessItsWeaponSaysOtherwise() {
        assertStopped(arena -> swing(arena, weapon(Combo.SINGLE).build()));
        assertStopped(false, arena -> {
            swing(arena, weapon(Combo.SINGLE).throughWalls().build());
            return arena.foe;
        }, ThroughWallsTest::hurt);
    }

    /**
     * The first strike lands on this side of the wall, then the foe gets behind it.
     */
    @Test
    void theLaterStrikesOfASwingAreToo() {
        for (boolean through : new boolean[]{false, true}) {
            var arena = new Arena(Blocks.WALL, Blocks.WALL);
            pos(arena.foe).set(6, 6, FLOOR);
            arena.hero.getComponent(AimComponent.class).orElseThrow().dir.set(0, 1);
            var weapon = weapon(Combo.of(0.1f, 100, 100));
            swing(arena, (through ? weapon.throughWalls() : weapon).build());
            var health = arena.foe.getComponent(HealthComponent.class).orElseThrow();
            double first = health.current();
            assertTrue(first < 1000);
            pos(arena.foe).set(8, 5, FLOOR);
            arena.ticks(20);
            assertEquals(through, health.current() < first);
        }
    }

    /**
     * Of a mob whose spear reaches past the block between them.
     */
    @Test
    void aMobsStrikeIsAndItDoesNotEvenWindUp() {
        assertStopped(true, arena -> {
            arena.world.despawn(arena.foe);
            arena.world.addSystem(new StrikeSystem(new SplittableRandom(1), arena.hits));
            EnemySpawner.spawn(arena.world, Enemies.ORC_LANCER, 7.85f, 5);
            pos(arena.hero).x = 6.15f;
            arena.ticks(1);
            boolean struck = arena.world.first(StrikeComponent.class).orElseThrow()
                .getComponent(StrikeComponent.class).orElseThrow().windingUp();
            arena.ticks(90);
            assertEquals(struck, hurt(arena.hero));
            return arena.hero;
        }, ThroughWallsTest::hurt);
    }

    @Test
    void whoGetsBehindAWallDuringTheWindUpIsSafe() {
        for (boolean hides : new boolean[]{false, true}) {
            var arena = new Arena(Blocks.WALL, Blocks.WALL);
            arena.world.despawn(arena.foe);
            arena.world.addSystem(new StrikeSystem(new SplittableRandom(1), arena.hits));
            EnemySpawner.spawn(arena.world, Enemies.ORC_LANCER, 7.85f, 5);
            pos(arena.hero).set(9.5f, 5, FLOOR);
            arena.ticks(5);
            if (hides) pos(arena.hero).x = 6.15f;
            arena.ticks(60);
            assertEquals(!hides, hurt(arena.hero));
        }
    }

    @Test
    void aLeapsLandingIs() {
        assertStopped(arena -> new Landing(new DashBlow(HIT, 0), BLOW, null).ended(arena.world, arena.hits, arena.hero,
            new DashComponent(new Vector2(1, 0), 1, 1, null, 0), pos(arena.hero)));
    }

    /**
     * It reaches past nothing wider than a trunk.
     */
    @Test
    void aDashPassingByIs() {
        for (boolean trunk : new boolean[]{false, true}) {
            var arena = trunk ? new Arena(Blocks.TRUNK, Blocks.TRUNK) : new Arena();
            pos(arena.hero).x = 6.6f;
            pos(arena.foe).x = 7.4f;
            new Passing(new DashBlow(HIT, 0)).moving(arena.world, arena.hits, arena.hero,
                new DashComponent(new Vector2(0, 1), 1, 1, null, 0), pos(arena.hero));
            assertEquals(!trunk, hurt(arena.foe));
        }
    }

    /**
     * A mob runs along the wall at a hero on its side, and a pet stands on the other.
     */
    @Test
    void aRushIs() {
        assertStopped(true, arena -> {
            arena.world.despawn(arena.foe);
            pos(arena.hero).set(6, 8, FLOOR);
            var pet = arena.actor(Team.HEROES, 8, 5);
            var mob = EnemySpawner.spawn(arena.world, Enemies.ORC_BRUTE, 6, 2);
            mob.getComponent(PerksComponent.class).orElseThrow().remove(BullRush.class);
            new BullRush(new Rush(2, 7, 0.2f, 12, 1, 0, 5).reaching(2)).give(mob);
            mob.getComponent(RushComponent.class).orElseThrow().cooldown = 0;
            // After the hero, though the pet is nearer.
            mob.getComponent(ChaseAIComponent.class).orElseThrow().chasing = true;
            mob.getComponent(AggroComponent.class).orElseThrow().provoke(arena.hero);
            arena.world.addSystem(new RushSystem(new SplittableRandom(1), arena.level, arena.hits))
                .addSystem(new PhysicsSystem(arena.level));
            arena.ticks(90);
            assertTrue(hurt(arena.hero), "it ran");
            return pet;
        }, ThroughWallsTest::hurt);
    }

    private static Entity keg(Arena arena, float f, ChainReaction... upgrades) {
        return arena.thing(f, 5)
            .addComponent(KegComponent.class, new KegComponent(arena.hero, HIT, BLOW, false, 10, new KegCast("keg"),
                List.of(upgrades)))
            .addComponent(StruckComponent.class, new StruckComponent(arena.hero));
    }

    private static void blow(Arena arena, Entity keg) {
        keg.getComponent(StruckComponent.class).orElseThrow().struck = true;
        arena.world.addSystem(new KegSystem(arena.level, arena.hits));
        arena.ticks(1);
    }

    @Test
    void aKegsBlastIs() {
        assertStopped(arena -> blow(arena, keg(arena, 6)));
    }

    @Test
    void oneKegSettingOffTheNextIsNot() {
        assertStopped(false, arena -> {
            var next = keg(arena, 8, new ChainReaction(1, 0));
            blow(arena, keg(arena, 6, new ChainReaction(1, 0)));
            return next;
        }, keg -> !keg.getComponent(KegComponent.class).orElseThrow().waiting());
    }

    @Test
    void aHeavyArrowIs() {
        assertStopped(arena -> {
            arena.thing(6, 5).addComponent(HeavyArrowComponent.class, new HeavyArrowComponent(arena.hero, HIT, BLOW, 0, 0));
            arena.world.addSystem(new HeavyArrowSystem(arena.level, arena.hits));
            arena.ticks(1);
        });
    }

    @Test
    void shrapnelIs() {
        assertStopped(arena -> new Shrapnel(10, BLOW)
            .burst(arena.world, arena.hits, arena.hero, arena.actor(Team.MONSTERS, 6, 5)));
    }

    @Test
    void whatAHitSpillsOverIs() {
        assertStopped(arena -> arena.aftermath(arena.actor(Team.MONSTERS, 6, 5), new Spill(arena.hero, HIT, BLOW)));
    }

    @Test
    void aPullIsNot() {
        assertStopped(false, arena -> {
            arena.aftermath(arena.actor(Team.MONSTERS, 6, 5),
                new Pull(arena.hero, HitArea.lying(new Sphere(2.5f)), 1));
            return arena.foe;
        }, foe -> foe.hasComponent(KnockbackComponent.class));
    }

    /**
     * It bursts on a foe right at the wall.
     */
    @Test
    void theSplashOfAProjectileIs() {
        assertStopped(arena -> {
            var near = arena.actor(Team.MONSTERS, 6, 5);
            ProjectileSpawner.spawn(arena.world, Projectiles.ARROW.splash(2.5f), arena.hero,
                new Vector3(4, 5, FLOOR + Launch.HEIGHT), new Vector3(12, 0, 0), new Vector2(1, 0), 0, HIT);
            arena.world.addSystem(new PhysicsSystem(arena.level))
                .addSystem(new ProjectileSystem(new SplittableRandom(1), arena.level, arena.hits));
            arena.ticks(30);
            assertTrue(hurt(near));
        });
    }

    private static Entity guard(Arena arena, boolean over) {
        var bastion = new BastionComponent(new Bastion(new Sphere(2.5f), 0.5, 60, BLOW));
        bastion.blocked = 50;
        bastion.over = over;
        arena.world.addSystem(new BastionSystem(arena.hits));
        return arena.hero.addComponent(BastionComponent.class, bastion);
    }

    @Test
    void theBurstOfABastionIsButNotItsCover() {
        assertStopped(arena -> {
            guard(arena, true);
            arena.ticks(1);
        });
        assertStopped(false, arena -> {
            // Its back to the ally.
            guard(arena, false).getComponent(AimComponent.class).orElseThrow().dir.set(-1, 0);
            var ally = arena.actor(Team.HEROES, 8, 5);
            arena.ticks(1);
            return ally;
        }, ThroughWallsTest::hasPerk);
    }

    private static boolean hasPerk(Entity e) {
        return !e.getComponent(PerksComponent.class).orElseThrow().all().isEmpty();
    }

    @Test
    void groundThatHurtsIsNot() {
        assertStopped(false, arena -> {
            arena.thing(6, 5).addComponent(HurtingGroundComponent.class,
                new HurtingGroundComponent(arena.hero, HIT, new Sphere(2.5f), 1));
            arena.world.addSystem(new HurtingGroundSystem(arena.hits));
            arena.ticks(1);
            return arena.foe;
        }, ThroughWallsTest::hurt);
    }

    @Test
    void aTauntIsNot() {
        assertStopped(false, arena -> {
            var targets = new Targeting();
            targets.refresh(arena.world);
            Taunting.taunt(targets, arena.hero, middle(arena.hero), new Sphere(2.5f), 5);
            return arena.foe;
        }, foe -> foe.getComponent(AggroComponent.class).orElseThrow().taunted);
    }

    @Test
    void aHealIsNot() {
        assertStopped(false, arena -> {
            var ally = arena.actor(Team.HEROES, 8, 5);
            ally.getComponent(HealthComponent.class).orElseThrow().set(500);
            var targets = new Targeting();
            targets.refresh(arena.world);
            targets.eachAlly(arena.hero, middle(arena.hero), new Sphere(2.5f),
                friend -> arena.hits.healing().heal(arena.hero, friend, 100));
            return ally;
        }, ally -> ally.getComponent(HealthComponent.class).orElseThrow().current() > 500);
    }

    @Test
    void aTrapIsNot() {
        assertStopped(false, arena -> {
            arena.thing(6, 5).addComponent(TrapComponent.class,
                new TrapComponent(arena.hero, new Sphere(2.5f), Effects.STUNNED, 1));
            arena.world.addSystem(new TrapSystem(arena.hits));
            arena.ticks(1);
            return arena.foe;
        }, foe -> foe.getComponent(EffectsComponent.class).orElseThrow().has(Effects.STUNNED));
    }

    @Test
    void aFieldThatSlowsIsNot() {
        assertStopped(false, arena -> {
            arena.thing(6, 5).addComponent(SlowFieldComponent.class,
                new SlowFieldComponent(arena.hero, new Sphere(2.5f), Effects.SLOWED, 0.5f));
            arena.world.addSystem(new SlowFieldSystem());
            arena.ticks(1);
            return arena.foe;
        }, foe -> foe.getComponent(EffectsComponent.class).orElseThrow().has(Effects.SLOWED));
    }

    @Test
    void aSanctuaryIsNot() {
        assertStopped(false, arena -> {
            pos(arena.hero).x = 8;
            var totem = new TotemComponent(Totems.HEALING, arena.hero, "sanctuary");
            totem.reach = new Sphere(2.5f);
            arena.actor(Team.HEROES, 6, 5).addComponent(SanctuaryComponent.class, new SanctuaryComponent())
                .addComponent(TotemComponent.class, totem);
            arena.world.addSystem(new SanctuarySystem());
            arena.ticks(1);
            return arena.hero;
        }, ThroughWallsTest::hasPerk);
    }
}
