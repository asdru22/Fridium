package io.github.asdru22.fridium.systems.input;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.ArrowRainComponent;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.ability.HeavyArrowComponent;
import io.github.asdru22.fridium.components.ability.JudgementComponent;
import io.github.asdru22.fridium.components.ability.KegComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.AttackerComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.RangedAttackComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.abilities.Ability;
import io.github.asdru22.fridium.content.abilities.HeavyArrowAbility;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol.CastResult.Outcome;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.ability.ArrowRainSystem;
import io.github.asdru22.fridium.systems.ability.HeavyArrowSystem;
import io.github.asdru22.fridium.systems.ability.KegSystem;
import io.github.asdru22.fridium.systems.combat.ProjectileSystem;
import io.github.asdru22.fridium.systems.combat.ShootInputSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Optional;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The cursor is a point in the world with a height of its own: shots go there, and what falls lands on the floor below.
 * A field with a bridge over its row {@link #BRIDGE}, its floor two blocks over the grass, and a tower at
 * ({@link #TOWER}, {@link #TOWER}). Nothing falls here but arrows: whoever is up stays there.
 */
@ExtendWith(TestItems.class)
class AimAtHeightTest {
    private static final float FLOOR = Level.FLOOR_H;
    private static final int BRIDGE = 5, TOWER = 12;
    /**
     * Height of the way over the bridge, and of the top of the tower.
     */
    private static final float OVER = FLOOR + 3, TOP = FLOOR + 4;

    private final Level level = level();
    private final World world = new World();
    private final Entity archer;

    AimAtHeightTest() {
        var hits = new HitResolver(new SplittableRandom(1));
        world.addSystem(new PlayerInputSystem(level)).addSystem(new PhysicsSystem(level))
            .addSystem(new ProjectileSystem(new SplittableRandom(2), level, hits)).addSystem(new KegSystem(level, hits))
            .addSystem(new ShootInputSystem(hits)).addSystem(new HeavyArrowSystem(level, hits))
            .addSystem(new ArrowRainSystem(level, new SplittableRandom(3)));
        archer = actor(Team.HEROES, 5, 10, FLOOR)
            .addComponent(PlayerInputComponent.class, new PlayerInputComponent())
            .addComponent(AbilitiesComponent.class, new AbilitiesComponent())
            .addComponent(ManaComponent.class, new ManaComponent(1000))
            .addComponent(VelocityComponent.class, new VelocityComponent())
            .addComponent(AimComponent.class, new AimComponent())
            .addComponent(AttackerComponent.class, new AttackerComponent(Hit.Kind.RANGED))
            .addComponent(RangedAttackComponent.class, new RangedAttackComponent(TestItems.BOW));
        archer.getComponent(StatsComponent.class).orElseThrow().with(Stat.ATTACK_SPEED, 1)
            .with(Stat.PROJECTILE_SPEED, 15).with(Stat.RANGE, 10).with(Stat.DAMAGE, 5);
    }

    private static Level level() {
        var b = Level.builder(20, 20);
        for (int f = 0; f < 20; f++)
            for (int g = 0; g < 20; g++)
                b.column(f, g, g == BRIDGE ? Blocks.stack(Blocks.GRASS, Blocks.AIR, Blocks.AIR, Blocks.WALL)
                    : f == TOWER && g == TOWER ? Blocks.stack(Blocks.GRASS, Blocks.WALL, Blocks.WALL, Blocks.WALL, Blocks.WALL)
                    : Blocks.stack(Blocks.GRASS));
        return b.build();
    }

    private Entity actor(Team team, float f, float g, float h) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, h))
            .addComponent(HealthComponent.class, new HealthComponent(10000))
            .addComponent(StatsComponent.class, new StatsComponent().with(Stat.CRIT_CHANCE, -5))
            .addComponent(EffectsComponent.class, new EffectsComponent())
            .addComponent(TeamComponent.class, new TeamComponent(team));
    }

    private Entity foe(float f, float g, float h) {
        return actor(Team.MONSTERS, f, g, h);
    }

    private static Vector3 pos(Entity e) {
        return e.getComponent(TransformComponent.class).orElseThrow().pos;
    }

    private static Vector3 middle(Entity e) {
        return HitboxComponent.middle(e, pos(e));
    }

    private static boolean hurt(Entity e) {
        var health = e.getComponent(HealthComponent.class).orElseThrow();
        return health.current() < health.max();
    }

    private void pass(float seconds) {
        for (int i = 0; i < Math.round(seconds / Network.TICK); i++) world.update(Network.TICK);
    }

    private void shoot(Vector3 at) {
        var in = archer.getComponent(PlayerInputComponent.class).orElseThrow();
        in.aim.set(at);
        in.attacks = 1;
        pass(1.5f);
    }

    /**
     * Casts at {@code at}, and a tick passes.
     */
    private void cast(Ability ability, Vector3 at) {
        ability.cast(world, archer, at);
        world.update(Network.TICK);
    }

    private <T extends Component> Vector3 only(Class<T> type) {
        return pos(world.find(type, TransformComponent.class, (e, c, t) -> true).orElseThrow());
    }

    @Test
    void anArrowHitsWhoeverItIsAimedAtHighUp() {
        for (float tiles : new float[]{2, 5, 8}) {
            var foe = foe(5 + tiles, 10, FLOOR + 5);
            shoot(middle(foe));
            assertTrue(hurt(foe), tiles + " tiles away");
            world.despawn(foe);
        }
    }

    @Test
    void anArrowAimedAtTheFloorFliesOnToWhoeverIsBehindThatPoint() {
        var behind = foe(11, 10, FLOOR);
        shoot(new Vector3(8, 10, FLOOR));
        assertTrue(hurt(behind));
    }

    @Test
    void anArrowAimedAtASideSticksThere() {
        pos(archer).set(6, TOWER, FLOOR);
        var side = new Vector3(TOWER - 0.52f, TOWER, FLOOR + 3);
        shoot(side);
        assertTrue(only(ProjectileComponent.class).dst(side) < 0.4f, "stuck at " + only(ProjectileComponent.class));
    }

    @Test
    void anArrowAimedUnderTheBridgeHitsWhoeverIsThereAndNotOnIt() {
        var under = foe(5, BRIDGE, FLOOR);
        var over = foe(5, BRIDGE, OVER);
        shoot(new Vector3(5, BRIDGE, FLOOR));
        assertTrue(hurt(under));
        assertFalse(hurt(over));
    }

    @Test
    void rainAimedAtTheSideOfATowerFallsAtItsFootAndOnItsTopThere() {
        cast(Abilities.ARROW_RAIN, new Vector3(TOWER - 0.52f, TOWER, FLOOR + 3));
        assertEquals(FLOOR, only(ArrowRainComponent.class).z);
        world.despawn(world.first(ArrowRainComponent.class).orElseThrow());
        world.update(0);
        cast(Abilities.ARROW_RAIN, new Vector3(TOWER, TOWER, TOP));
        assertEquals(TOP, only(ArrowRainComponent.class).z);
    }

    @Test
    void rainAimedUnderTheBridgeFallsThere() {
        var under = foe(8, BRIDGE, FLOOR);
        var over = foe(8, BRIDGE, OVER);
        cast(Abilities.ARROW_RAIN, new Vector3(8, BRIDGE, FLOOR));
        assertEquals(new Vector3(8, BRIDGE, FLOOR), only(ArrowRainComponent.class));
        pass(4);
        assertTrue(hurt(under));
        assertFalse(hurt(over));
    }

    @Test
    void rainAimedAtTheBridgeFallsOnIt() {
        var under = foe(8, BRIDGE, FLOOR);
        var over = foe(8, BRIDGE, OVER);
        cast(Abilities.ARROW_RAIN, new Vector3(8, BRIDGE, OVER));
        assertEquals(OVER, only(ArrowRainComponent.class).z);
        pass(4);
        assertTrue(hurt(over));
        assertFalse(hurt(under));
    }

    @Test
    void rainAimedAtSomeoneInTheAirFallsBelowThem() {
        cast(Abilities.ARROW_RAIN, middle(foe(8, 10, FLOOR + 2)));
        assertEquals(FLOOR, only(ArrowRainComponent.class).z);
    }

    @Test
    void aHeavyArrowAndItsTotemStandUnderTheBridge() {
        var under = foe(8, BRIDGE, FLOOR);
        var over = foe(8, BRIDGE, OVER);
        cast(Abilities.HEAVY_ARROW, new Vector3(8, BRIDGE, FLOOR));
        assertEquals(FLOOR, only(HeavyArrowComponent.class).z);
        pass(HeavyArrowAbility.SECONDS + 0.1f);
        assertTrue(hurt(under));
        assertFalse(hurt(over));
        assertSame(Totems.HEAVY_ARROW, world.first(TotemComponent.class).orElseThrow()
            .getComponent(TotemComponent.class).orElseThrow().def);
        assertEquals(FLOOR, only(TotemComponent.class).z);
    }

    @Test
    void aKegStandsUnderTheBridgeOrOnItAsAimed() {
        pos(archer).set(5, 7, FLOOR);
        cast(Abilities.POWDER_KEG, new Vector3(5, BRIDGE, FLOOR));
        assertEquals(new Vector3(5, BRIDGE, FLOOR), only(KegComponent.class));
        world.despawn(world.first(KegComponent.class).orElseThrow());
        world.update(0);
        pos(archer).set(7, BRIDGE, OVER);
        cast(Abilities.POWDER_KEG, new Vector3(5, BRIDGE, OVER));
        assertEquals(new Vector3(5, BRIDGE, OVER), only(KegComponent.class));
    }

    @Test
    void judgementTakesTheOneUnderTheCursorAndNotOneNearerOnTheFloor() {
        var up = foe(8, 10, FLOOR + 2);
        var below = foe(8.05f, 10, FLOOR);
        Abilities.JUDGEMENT.cast(world, archer, middle(up));
        assertSame(up, archer.getComponent(JudgementComponent.class).orElseThrow().marked);
        Abilities.JUDGEMENT.cast(world, archer, new Vector3(8, 10, FLOOR));
        assertSame(below, archer.getComponent(JudgementComponent.class).orElseThrow().marked);
    }

    @Test
    void judgementReachesNobodyFarUp() {
        var foe = foe(6, 10, FLOOR + 12);
        assertEquals(Optional.of(Outcome.NO_TARGET), Abilities.JUDGEMENT.refuse(world, archer, middle(foe)));
    }

    @Test
    void aLeapGoesToNobodyItCannotGetUpTo() {
        // It stops short of whom it goes to, and goes all the way without anyone.
        leapAt(foe(8, 10, FLOOR + 3), 3);
        leapAt(foe(8, 10, FLOOR), 2.4f);
        leapAt(foe(8, 10, FLOOR + 0.5f), 2.4f);
    }

    private void leapAt(Entity foe, float tiles) {
        Abilities.INTERCEPT.cast(world, archer, middle(foe));
        var dash = archer.getComponent(DashComponent.class).orElseThrow();
        assertEquals(tiles, dash.speed * dash.timeLeft(Network.TICK), 0.3f);
        archer.removeComponent(DashComponent.class);
        world.despawn(foe);
        world.update(0);
    }

    @Test
    void theHookIsNotThrownStraightUp() {
        assertEquals(Optional.of(Outcome.TOO_CLOSE),
            Abilities.GRAPPLING_HOOK.refuse(world, archer, new Vector3(pos(archer)).add(0, 0, 4)));
        assertEquals(Optional.empty(),
            Abilities.GRAPPLING_HOOK.refuse(world, archer, new Vector3(pos(archer)).add(0.5f, 0, 4)));
        assertTrue(Combat.alive(archer));
    }

    @Test
    void theServerTellsAFloorFromASideAndFromACreature() {
        assertTrue(onFloor(8, 10, FLOOR));
        assertTrue(onFloor(8, BRIDGE, FLOOR));
        assertTrue(onFloor(8, BRIDGE, OVER));
        assertTrue(onFloor(TOWER, TOWER, TOP));
        assertFalse(onFloor(8, 10, FLOOR + 0.5f));
        assertFalse(onFloor(TOWER - 0.52f, TOWER, FLOOR + 2));
        assertTrue(onFloor(-5, 10, FLOOR), "outside the map the client gives the height of the floor");
    }

    private boolean onFloor(float f, float g, float h) {
        archer.getComponent(PlayerInputComponent.class).orElseThrow().aim.set(f, g, h);
        world.update(0);
        var aim = archer.getComponent(AimComponent.class).orElseThrow();
        assertEquals(new Vector3(f, g, h), aim.target);
        assertEquals(1, new Vector2(aim.dir).len(), 1e-3f);
        return aim.onFloor;
    }
}
