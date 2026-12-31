package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.AttackBoost;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.ability.TripwireComponent;
import io.github.asdru22.fridium.components.ability.WireComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.control.ControlComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.TripwireAbilities;
import io.github.asdru22.fridium.content.abilities.TripwireAbility;
import io.github.asdru22.fridium.content.effects.TripwireEffects;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.projectiles.ProjectileDef;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.combat.EffectRuleSystem;
import io.github.asdru22.fridium.systems.combat.EffectSystem;
import io.github.asdru22.fridium.systems.combat.HitReactionSystem;
import io.github.asdru22.fridium.systems.combat.ProjectileSystem;
import io.github.asdru22.fridium.systems.combat.RepeatShotSystem;
import io.github.asdru22.fridium.systems.combat.ShootInputSystem;
import io.github.asdru22.fridium.systems.input.PlayerInputSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tripwire from its cast to the end of its wire, shot by a real archer with a bow of 1 damage. Open grass of 20 by 20.
 */
class WireSystemTest {
    private static final int SIZE = 20;
    private static final float HALF = TripwireAbility.EVERY;

    private final HitResolver hits = new HitResolver(new SplittableRandom(1));
    private final Level level = open();
    private final World world = new World()
        .addSystem(new PlayerInputSystem(level, hits, (connection, mana) -> {
        }))
        .addSystem(new EffectRuleSystem())
        .addSystem(new PhysicsSystem(level))
        .addSystem(new ProjectileSystem(new SplittableRandom(2), level, hits))
        .addSystem(new WireSystem(level, hits))
        .addSystem(new HitReactionSystem(level))
        .addSystem(new EffectSystem())
        .addSystem(new RepeatShotSystem())
        .addSystem(new ShootInputSystem(hits));

    private static Level open() {
        var rows = new String[SIZE];
        Arrays.fill(rows, ".".repeat(SIZE));
        rows[0] = "P" + ".".repeat(SIZE - 1);
        return Level.parse(rows);
    }

    private Entity archer(float f, float g) {
        return archer(f, g, Projectiles.ARROW);
    }

    private Entity archer(float f, float g, ProjectileDef projectile) {
        var bow = ItemDef.builder("wire_bow").sprite(Sprites.MISSING_ITEM).type(ItemType.BOW).rarity(Rarity.COMMON)
            .ranged(projectile).bonuses(Bonus.flat(Stat.DAMAGE, 1), Bonus.flat(Stat.RANGE, 5),
                Bonus.flat(Stat.PROJECTILE_SPEED, 16), Bonus.flat(Stat.ATTACK_SPEED, 5)).build();
        var inventory = new InventoryComponent(HeroClass.ARCHER);
        int free = inventory.firstFree();
        assertTrue(inventory.store(ItemInstance.plain(bow)));
        assertTrue(inventory.move(free, InventoryComponent.slotCell(bow.type().slot())));
        var hero = Hero.spawn(world, Heroes.of(HeroClass.ARCHER), f, g,
            new SkillsComponent(SkillTrees.of(HeroClass.ARCHER), 0), inventory);
        hero.getComponent(StatsComponent.class).orElseThrow().with(Stat.CRIT_CHANCE, -5);
        return hero;
    }

    private Entity actor(Team team, float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(1000))
            .addComponent(StatsComponent.class, new StatsComponent())
            .addComponent(TeamComponent.class, new TeamComponent(team));
    }

    private void cast(Entity hero) {
        TripwireAbilities.TRIPWIRE.cast(world, hero, new Vector3());
    }

    /**
     * One attack toward (f, g), and time for its shot to stop.
     */
    private void shoot(Entity hero, float f, float g) {
        click(hero, f, g);
        pass(1);
    }

    private void click(Entity hero, float f, float g) {
        var input = hero.getComponent(PlayerInputComponent.class).orElseThrow();
        input.aim.set(f, g, Level.FLOOR_H);
        input.attacks = 1;
        world.update(Network.TICK);
    }

    private void pass(float seconds) {
        for (int i = 0; i < Math.round(seconds / Network.TICK); i++) world.update(Network.TICK);
    }

    private List<WireComponent> wires() {
        var wires = new ArrayList<WireComponent>();
        world.each(WireComponent.class, wires::add);
        return wires;
    }

    /**
     * The only wire there is.
     */
    private WireComponent wire() {
        assertEquals(1, wires().size());
        return wires().getFirst();
    }

    /**
     * A wire of {@code owner} along f, on row {@code g}.
     */
    private void string(Entity owner, float g) {
        var tripwire = new TripwireComponent(2);
        tripwire.ends[0] = new Vector3(3, g, Level.FLOOR_H);
        tripwire.ends[1] = new Vector3(8, g, Level.FLOOR_H);
        tripwire.shot = 2;
        owner.addComponent(TripwireComponent.class, tripwire);
        world.update(Network.TICK);
    }

    private static double lost(Entity e) {
        var health = e.getComponent(HealthComponent.class).orElseThrow();
        double lost = health.max() - health.current();
        health.set(health.max());
        return lost;
    }

    @Test
    void theNextTwoArrowsGetAWireBetweenThem() {
        var hero = archer(10, 3);
        cast(hero);
        shoot(hero, 7, 10);
        assertTrue(wires().isEmpty());
        shoot(hero, 11, 10);
        var corners = wire().corners;
        assertEquals(2, corners.size());
        // As far as the bow shoots, toward where each was aimed.
        assertEquals(5, corners.getFirst().dst(10, 3, Level.FLOOR_H), 0.4f);
        assertTrue(corners.getFirst().x < 9 && corners.getLast().x > 10, corners.toString());
        assertEquals(Level.FLOOR_H, corners.getFirst().z, 1e-4f);
        assertFalse(hero.getComponent(EffectsComponent.class).orElseThrow().has(TripwireEffects.TRIPWIRE));

        shoot(hero, 14, 3);
        shoot(hero, 14, 5);
        assertSame(corners, wire().corners, "later arrows string nothing");
    }

    @Test
    void anElectricFieldTakesThreeArrows() {
        var hero = archer(10, 5);
        TripwireAbilities.ELECTRIC_FIELD.cast(world, hero, new Vector3());
        shoot(hero, 8, 10);
        shoot(hero, 12, 10);
        assertTrue(wires().isEmpty());
        shoot(hero, 14, 6);
        assertTrue(wire().closed);
        assertEquals(3, wire().corners.size());
        assertFalse(hero.getComponent(EffectsComponent.class).orElseThrow().has(TripwireEffects.ELECTRIC_FIELD));
    }

    @Test
    void anEndIsAtTheFeetOfAFoeThatWasHit() {
        var hero = archer(10, 3);
        var foe = actor(Team.MONSTERS, 10, 6);
        cast(hero);
        shoot(hero, 10, 6);
        assertEquals(1, lost(foe), 1e-3, "the arrow still does its damage");
        shoot(hero, 13, 6);
        var end = wire().corners.getFirst();
        assertTrue(Vector2.dst(end.x, end.y, 10, 6) <= 0.36f, end.toString());
        assertEquals(Level.FLOOR_H, end.z, 1e-4f);
        assertTrue(lost(foe) > 0, "it stands in the wire");
    }

    @Test
    void anArrowThatFliesOnEndsAtItsLastPlace() {
        var hero = archer(10, 3, Projectiles.ARROW.piercing(1));
        actor(Team.MONSTERS, 10, 5);
        actor(Team.MONSTERS, 10, 6.5f);
        cast(hero);
        shoot(hero, 10, 9);
        shoot(hero, 14, 6);
        assertEquals(6.5f, wire().corners.getFirst().y, 0.4f);
    }

    @Test
    void aShotOfAnAttackMadeAgainDoesNotCount() {
        var hero = archer(10, 3);
        hero.getComponent(PerksComponent.class).orElseThrow().add("test", new Perk() {
            @Override
            public AttackBoost attacking(Entity self, AttackBoost boost) {
                return boost.again();
            }
        });
        cast(hero);
        shoot(hero, 7, 10);
        assertTrue(wires().isEmpty());
        assertEquals(1, hero.getComponent(TripwireComponent.class).orElseThrow().shot);
        shoot(hero, 11, 10);
        wire();
    }

    @Test
    void aFoeInItIsHurtEveryHalfSecond() {
        var hero = archer(10, 15);
        var inIt = actor(Team.MONSTERS, 5, 3);
        var beside = actor(Team.MONSTERS, 5, 3.6f);
        string(hero, 3);
        double hit = lost(inIt);
        assertEquals(wire().hit.amount(), hit, 1e-3);
        pass(HALF - 2 * Network.TICK);
        assertEquals(0, lost(inIt));
        pass(3 * Network.TICK);
        assertEquals(hit, lost(inIt), 1e-3);
        pass(3 * HALF);
        assertEquals(3 * hit, lost(inIt), 1e-3);
        assertEquals(0, lost(beside));
    }

    @Test
    void steppingOutAndBackInDoesNotHurtSooner() {
        var foe = actor(Team.MONSTERS, 5, 3);
        string(archer(10, 15), 3);
        lost(foe);
        var pos = foe.getComponent(TransformComponent.class).orElseThrow().pos;
        pos.y = 5;
        pass(HALF / 2);
        pos.y = 3;
        pass(HALF / 4);
        assertEquals(0, lost(foe));
        pass(HALF / 2);
        assertTrue(lost(foe) > 0);
    }

    @Test
    void alliesPass() {
        var hero = archer(10, 15);
        var ally = actor(Team.HEROES, 5, 3);
        hero.getComponent(TransformComponent.class).orElseThrow().pos.set(6, 3, Level.FLOOR_H);
        double before = hero.getComponent(HealthComponent.class).orElseThrow().current();
        string(hero, 3);
        pass(1);
        assertEquals(0, lost(ally));
        assertEquals(before, hero.getComponent(HealthComponent.class).orElseThrow().current());
    }

    @Test
    void itsFramesDoNotShieldFromArrows() {
        var hero = archer(10, 15);
        var foe = actor(Team.MONSTERS, 5, 3);
        string(hero, 3);
        assertTrue(lost(foe) > 0);
        assertTrue(hits.canHit(hero, foe));
    }

    @Test
    void lastsItsTime() {
        string(archer(10, 15), 3);
        pass(TripwireAbility.SECONDS - 0.1f);
        wire();
        pass(0.2f);
        assertTrue(wires().isEmpty());
    }

    @Test
    void aNewOneReplacesTheLastOfItsHeroOnly() {
        var hero = archer(10, 15);
        var other = archer(12, 15);
        string(hero, 3);
        string(other, 5);
        string(hero, 7);
        assertEquals(List.of(5f, 7f), wires().stream().map(w -> w.corners.getFirst().y).toList());
    }

    @Test
    void isLostWithoutASecondShotInTime() {
        var hero = archer(10, 3);
        cast(hero);
        shoot(hero, 7, 10);
        pass(TripwireAbility.WAIT);
        assertFalse(hero.hasComponent(TripwireComponent.class));
        shoot(hero, 11, 10);
        assertTrue(wires().isEmpty());
    }

    @Test
    void aSecondShotInTheLastMomentStillCounts() {
        var hero = archer(10, 3);
        cast(hero);
        shoot(hero, 7, 10);
        pass(TripwireAbility.WAIT - 1.1f);
        click(hero, 11, 10);
        assertTrue(world.first(ProjectileComponent.class).isPresent());
        pass(1);
        wire();
    }

    @Test
    void goesWithItsOwner() {
        var dead = archer(10, 15);
        string(dead, 3);
        dead.getComponent(HealthComponent.class).orElseThrow().set(0);
        world.update(Network.TICK);
        assertTrue(wires().isEmpty());

        var away = archer(10, 15);
        string(away, 3);
        world.despawn(away);
        pass(2 * Network.TICK);
        assertTrue(wires().isEmpty());
    }

    @Test
    void dyingLosesOneNotStrungYet() {
        var hero = archer(10, 3);
        cast(hero);
        shoot(hero, 7, 10);
        click(hero, 11, 10);
        // What DeathSystem does.
        hero.removeComponents(ControlComponent.class);
        pass(1);
        assertTrue(wires().isEmpty());
    }
}
