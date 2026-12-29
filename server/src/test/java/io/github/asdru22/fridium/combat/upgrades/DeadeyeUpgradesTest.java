package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.CombatRecord;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.ManaDrain;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.BeamComponent;
import io.github.asdru22.fridium.components.ability.ChargeComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.components.ability.WireComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.RangedAttackComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.ability.TimeStoppedComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.abilities.AbilityUpgrade;
import io.github.asdru22.fridium.content.abilities.ArrowRainAbility;
import io.github.asdru22.fridium.content.abilities.ChargedShotAbility;
import io.github.asdru22.fridium.content.abilities.HeavyArrowAbility;
import io.github.asdru22.fridium.content.abilities.LightBeamAbility;
import io.github.asdru22.fridium.content.abilities.TripwireAbility;
import io.github.asdru22.fridium.content.abilities.WireUpgrade;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.projectiles.ProjectileStyle;
import io.github.asdru22.fridium.content.skills.ArcherSkills;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.ability.ArrowRainSystem;
import io.github.asdru22.fridium.systems.ability.BeamSystem;
import io.github.asdru22.fridium.systems.ability.ChargeSystem;
import io.github.asdru22.fridium.systems.ability.HeavyArrowSystem;
import io.github.asdru22.fridium.systems.ability.HeldLightSystem;
import io.github.asdru22.fridium.systems.ability.TotemSystem;
import io.github.asdru22.fridium.systems.ability.WireSystem;
import io.github.asdru22.fridium.systems.combat.EffectSystem;
import io.github.asdru22.fridium.systems.combat.HitReactionSystem;
import io.github.asdru22.fridium.systems.combat.ProjectileSystem;
import io.github.asdru22.fridium.systems.combat.ShootInputSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What the Deadeye's skills do, each learned alone: the systems of a match that matter to them, in its order.
 */
@ExtendWith(TestItems.class)
class DeadeyeUpgradesTest {
    private static final int SIZE = 24, WALL = 20;
    private static final float TICK = Network.TICK, FLOOR = Level.FLOOR_H;
    private static final Overcharge OVERCHARGE = new Overcharge(80, 1.6f, 25);
    private static final EternalLight ETERNAL_LIGHT = new EternalLight(0.15, 0.2f, 15, 90);
    private static final int MANA = 100;

    private final HitResolver hits = new HitResolver(new SplittableRandom(1));
    private final World world = systems(walled());
    private final Entity archer = archer();

    private World systems(Level level) {
        return new World().addSystem(new ChargeSystem(CombatRecord.NONE)).addSystem(new PhysicsSystem(level))
            .addSystem(new WireSystem(level, hits)).addSystem(new BeamSystem(level, hits))
            .addSystem(new HeldLightSystem()).addSystem(new ShootInputSystem(hits))
            .addSystem(new ProjectileSystem(new SplittableRandom(2), level, hits))
            .addSystem(new HeavyArrowSystem(level, hits)).addSystem(new ArrowRainSystem(new SplittableRandom(3)))
            .addSystem(new TotemSystem(hits)).addSystem(new HitReactionSystem(level)).addSystem(new EffectSystem());
    }

    /**
     * Open floor with a wall along f = {@link #WALL}.
     */
    private static Level walled() {
        var b = Level.builder(SIZE, SIZE);
        for (int f = 0; f < SIZE; f++)
            for (int g = 0; g < SIZE; g++)
                b.column(f, g, f == WALL ? List.of(Blocks.GRASS, Blocks.WALL, Blocks.WALL) : List.of(Blocks.GRASS));
        return b.build();
    }

    private Entity actor(Team team, float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, FLOOR))
            .addComponent(HealthComponent.class, new HealthComponent(10000))
            .addComponent(StatsComponent.class, new StatsComponent().with(Stat.CRIT_CHANCE, -5))
            .addComponent(EffectsComponent.class, new EffectsComponent())
            .addComponent(TeamComponent.class, new TeamComponent(team));
    }

    /**
     * At (2, 10), aiming along f.
     */
    private Entity archer() {
        var archer = actor(Team.HEROES, 2, 10)
            .addComponent(AbilitiesComponent.class, new AbilitiesComponent())
            .addComponent(ManaComponent.class, new ManaComponent(MANA))
            .addComponent(AimComponent.class, new AimComponent())
            .addComponent(RangedAttackComponent.class, new RangedAttackComponent(TestItems.BOW));
        stats(archer).with(Stat.ATTACK_SPEED, 1).with(Stat.PROJECTILE_SPEED, 10).with(Stat.RANGE, 7);
        aim(archer, 12, 10);
        return archer;
    }

    private static void aim(Entity hero, float f, float g) {
        var at = pos(hero);
        var aim = hero.getComponent(AimComponent.class).orElseThrow();
        aim.target.set(f, g);
        aim.dir.set(f - at.x, g - at.y).nor();
        aim.ground = FLOOR;
    }

    private Entity foe(float f, float g) {
        return actor(Team.MONSTERS, f, g);
    }

    private void learn(AbilityUpgrade... upgrades) {
        for (var upgrade : upgrades) archer.getComponent(AbilitiesComponent.class).orElseThrow().upgrade(upgrade);
    }

    private void pass(float seconds) {
        for (int i = 0; i < Math.round(seconds / TICK); i++) world.update(TICK);
    }

    private void click() {
        Combat.clock(archer).orElseThrow().pressed = true;
        world.update(TICK);
    }

    private void charge(float seconds) {
        Abilities.CHARGED_SHOT.cast(world, archer, new Vector2(12, 10));
        pass(seconds);
    }

    /**
     * A beam that began this tick.
     */
    private BeamComponent beam() {
        learn(ETERNAL_LIGHT);
        charge(TICK);
        return archer.getComponent(BeamComponent.class).orElseThrow();
    }

    private static StatsComponent stats(Entity e) {
        return e.getComponent(StatsComponent.class).orElseThrow();
    }

    private static Vector3 pos(Entity e) {
        return e.getComponent(TransformComponent.class).orElseThrow().pos;
    }

    private static EffectsComponent effects(Entity e) {
        return e.getComponent(EffectsComponent.class).orElseThrow();
    }

    private static ManaComponent mana(Entity e) {
        return e.getComponent(ManaComponent.class).orElseThrow();
    }

    private static double lost(Entity e) {
        var health = e.getComponent(HealthComponent.class).orElseThrow();
        double lost = health.max() - health.current();
        health.set(health.max());
        return lost;
    }

    private List<ProjectileStyle> shots() {
        var shots = new ArrayList<ProjectileStyle>();
        world.each(ProjectileComponent.class, p -> shots.add(p.type.style()));
        return shots;
    }

    private Entity totem() {
        return world.find(TotemComponent.class, TransformComponent.class, (e, totem, t) -> true).orElse(null);
    }

    /**
     * What a foe in its way takes of a bolt charged for {@code seconds}.
     */
    private double boltAfter(float seconds) {
        var foe = foe(6, 10);
        charge(seconds);
        assertEquals(0, lost(foe));
        click();
        assertEquals(List.of(ProjectileStyle.LIGHT_BEAM), shots(), "a bolt and no arrow");
        pass(1);
        world.despawn(foe);
        return lost(foe);
    }

    @Test
    void theNextClickShootsTheChargeAndNoArrow() {
        assertEquals(LightBeamAbility.DAMAGE + 1, boltAfter(TICK), 1);
        assertFalse(archer.hasComponent(ChargeComponent.class));
        pass(1);
        assertEquals(ChargedShotAbility.FULL_DAMAGE, boltAfter(3), 1e-3, "no more than full");
        click();
        assertEquals(List.of(ProjectileStyle.ARROW), shots(), "the click after it attacks");
    }

    @Test
    void aChargeSlowsTheWalkUntilItIsShot() {
        stats(archer).with(Stat.MOVE_SPEED, 5);
        charge(0.5f);
        assertEquals(3, stats(archer).value(Stat.MOVE_SPEED), 1e-3);
        click();
        assertEquals(5, stats(archer).value(Stat.MOVE_SPEED), 1e-3);

        learn(new SureFooting(0.5f));
        charge(0.5f);
        assertEquals(4, stats(archer).value(Stat.MOVE_SPEED), 1e-3);
    }

    @Test
    void castingItAgainWhileChargingIsRefused() {
        var target = new Vector2(12, 10);
        assertTrue(Abilities.CHARGED_SHOT.refuse(world, archer, target).isEmpty());
        charge(0.5f);
        assertTrue(Abilities.CHARGED_SHOT.refuse(world, archer, target).isPresent());
        assertTrue(Abilities.HEAVY_ARROW.refuse(world, archer, target).isEmpty(), "anything else is not");
    }

    @Test
    void theChargeEndsWithDeath() {
        charge(0.5f);
        archer.getComponent(HealthComponent.class).orElseThrow().set(0);
        click();
        assertFalse(archer.hasComponent(ChargeComponent.class));
        assertFalse(shots().contains(ProjectileStyle.LIGHT_BEAM));
    }

    @Test
    void aChangeOfWeaponEndsTheChargeAndTheBeam() {
        var items = new InventoryComponent(HeroClass.ARCHER);
        archer.addComponent(InventoryComponent.class, items);
        int slot = InventoryComponent.slotCell(EquipSlot.WEAPON);
        assertTrue(items.store(ItemInstance.plain(TestItems.BOW)));
        assertTrue(items.move(0, slot));
        charge(0.5f);
        assertTrue(archer.hasComponent(ChargeComponent.class));
        items.remove(slot);
        world.update(TICK);
        assertFalse(archer.hasComponent(ChargeComponent.class));

        beam();
        assertTrue(items.store(ItemInstance.plain(TestItems.BOW)));
        assertTrue(items.move(0, slot));
        world.update(TICK);
        assertFalse(archer.hasComponent(BeamComponent.class));
        assertEquals(0, effects(archer).power(Effects.CHARGING));
    }

    @Test
    void overchargeGrowsPastFullForMana() {
        learn(OVERCHARGE);
        double damage = boltAfter(ChargedShotAbility.SECONDS + OVERCHARGE.seconds() + 1);
        assertEquals(160, damage, 1e-3);
        assertEquals(MANA - 25 * 1.6, mana(archer).current(), 1, "only while it grows");
    }

    @Test
    void overchargeStaysAsItIsWithoutMana() {
        learn(OVERCHARGE);
        mana(archer).set(10);
        assertEquals(ChargedShotAbility.FULL_DAMAGE + 80 * 10 / 40d, boltAfter(4), 1.5);
    }

    @Test
    void whereTimeStandsStillAnOverchargeIsFreeAndOverInAMoment() {
        archer.addComponent(TimeStoppedComponent.class, new TimeStoppedComponent());
        learn(OVERCHARGE);
        charge(ChargedShotAbility.SECONDS + ManaDrain.STOPPED_SECONDS - 0.2f);
        assertTrue(archer.hasComponent(ChargeComponent.class));
        pass(0.4f);
        assertFalse(archer.hasComponent(ChargeComponent.class));
        assertEquals(MANA, mana(archer).current());
    }

    @Test
    void burnThroughIgnoresHalfOfTheDefense() {
        assertEquals(boltAgainst(25), boltAgainst(50, new BurnThrough(0.5)), 1e-3);
        assertTrue(boltAgainst(50) < boltAgainst(25));
    }

    /**
     * What a full bolt of an archer with only {@code upgrades} deals to a foe with {@code defense}.
     */
    private double boltAgainst(double defense, AbilityUpgrade... upgrades) {
        archer.addComponent(AbilitiesComponent.class, new AbilitiesComponent());
        learn(upgrades);
        var foe = foe(6, 10);
        stats(foe).with(Stat.DEFENSE, defense);
        charge(2);
        click();
        pass(1);
        world.despawn(foe);
        return lost(foe);
    }

    @Test
    void castingStartsTheBeamAtOnceAndItHurtsEveryFoeInItAgainAndAgain() {
        var near = foe(6, 10);
        var far = foe(12, 10);
        var behind = foe(22, 10);
        var beside = foe(6, 12);
        beam();
        assertFalse(archer.hasComponent(ChargeComponent.class));
        double first = lost(near);
        assertEquals(LightBeamAbility.DAMAGE * 0.15, first, 0.2, "weak at first");
        assertEquals(first, lost(far), 1e-3);
        assertEquals(0, lost(beside));
        pass(0.1f);
        assertEquals(0, lost(near));
        pass(0.1f);
        assertTrue(lost(near) > first);
        pass(1);
        assertEquals(0, lost(behind), "a wall stops it");
    }

    /**
     * What the beam deals with one of its hits, about now.
     */
    private double beamHit(Entity foe) {
        lost(foe);
        pass(ETERNAL_LIGHT.every());
        return lost(foe);
    }

    @Test
    void theBeamGrowsAsAChargeWouldAndNoFurther() {
        var foe = foe(6, 10);
        beam();
        pass(ChargedShotAbility.SECONDS);
        assertEquals(ChargedShotAbility.FULL_DAMAGE * 0.15, beamHit(foe), 1e-3);
        pass(1);
        assertEquals(ChargedShotAbility.FULL_DAMAGE * 0.15, beamHit(foe), 1e-3);

        click();
        mana(archer).set(MANA);
        learn(OVERCHARGE);
        float seconds = ChargedShotAbility.SECONDS + OVERCHARGE.seconds() + 0.1f;
        charge(seconds);
        assertEquals(MANA - ETERNAL_LIGHT.mana() * seconds, mana(archer).current(), 1, "growing beyond full costs no more");
        assertEquals(160 * 0.15, beamHit(foe), 1e-3);
        pass(0.4f);
        assertEquals(160 * 0.15, beamHit(foe), 1e-3);
    }

    @Test
    void theBeamTurnsNoFasterThanItsLimit() {
        var beam = beam();
        aim(archer, 2, 20);
        pass(0.5f);
        assertEquals(45, beam.dir.angleDeg(), 0.5f);
        pass(0.6f);
        assertEquals(90, beam.dir.angleDeg(), 1e-3f);
        aim(archer, 3, 0);
        pass(0.1f);
        assertEquals(81, beam.dir.angleDeg(), 0.5f, "the shorter way");
    }

    @Test
    void aClickEndsTheBeamAndShootsNothing() {
        beam();
        pass(0.5f);
        assertTrue(effects(archer).power(Effects.CHARGING) > 0);
        click();
        assertFalse(archer.hasComponent(BeamComponent.class));
        assertEquals(List.of(), shots());
        assertEquals(0, effects(archer).power(Effects.CHARGING));
        pass(1);
        click();
        assertEquals(List.of(ProjectileStyle.ARROW), shots());
    }

    @Test
    void theBeamEndsWithoutMana() {
        beam();
        mana(archer).set(20);
        pass(1);
        assertTrue(archer.hasComponent(BeamComponent.class));
        assertEquals(20 - 15, mana(archer).current(), 0.3);
        pass(0.5f);
        assertFalse(archer.hasComponent(BeamComponent.class));
    }

    @Test
    void whereTimeStandsStillTheBeamIsFreeAndOverInAMoment() {
        archer.addComponent(TimeStoppedComponent.class, new TimeStoppedComponent());
        beam();
        pass(ManaDrain.STOPPED_SECONDS - 0.2f);
        assertTrue(archer.hasComponent(BeamComponent.class));
        pass(0.4f);
        assertFalse(archer.hasComponent(BeamComponent.class));
        assertEquals(MANA, mana(archer).current());
    }

    @Test
    void heavyArrowAndRainShotsLockEachOther() {
        var tree = SkillTrees.of(HeroClass.ARCHER);
        assertTrue(tree.rivals(ArcherSkills.HEAVY_ARROW).contains(ArcherSkills.RAIN_SHOTS));
        assertTrue(tree.rivals(ArcherSkills.RAIN_SHOTS).contains(ArcherSkills.HEAVY_ARROW));
    }

    @Test
    void theHeavyArrowLandsAfterItsWarningAndStands() {
        var foe = foe(8, 10);
        var beside = foe(8, 12);
        Abilities.HEAVY_ARROW.cast(world, archer, new Vector2(8, 10));
        pass(HeavyArrowAbility.SECONDS - 0.05f);
        assertEquals(0, lost(foe));
        assertNull(totem());
        pass(0.1f);
        assertEquals(HeavyArrowAbility.DAMAGE, lost(foe), 1e-3, "once, and the arrow seen falling hurts nobody");
        assertEquals(0, lost(beside));
        assertSame(Totems.HEAVY_ARROW, totem().getComponent(TotemComponent.class).orElseThrow().def);
        assertEquals(List.of(), shots());

        pass(0.5f);
        assertEquals(15, stats(beside).value(Stat.DAMAGE_TAKEN), 1e-3);
        assertEquals(0, stats(archer).value(Stat.DAMAGE_TAKEN), 1e-3);
        pos(beside).set(8, 16, FLOOR);
        pass(1);
        assertEquals(0, stats(beside).value(Stat.DAMAGE_TAKEN), 1e-3);
    }

    @Test
    void theHeavyArrowStandsBesideAWallItFallsInto() {
        Abilities.HEAVY_ARROW.cast(world, archer, new Vector2(WALL + 0.4f, 10));
        pos(archer).x = 12;
        Abilities.HEAVY_ARROW.cast(world, archer, new Vector2(WALL + 3, 10));
        pass(HeavyArrowAbility.SECONDS + 0.1f);
        assertNotNull(totem());
    }

    @Test
    void fullQuiverDropsArrowsAroundAHeavyArrow() {
        stats(archer).with(Stat.ARROW_RAIN_ARROWS, 5);
        Abilities.HEAVY_ARROW.cast(world, archer, new Vector2(8, 10));
        pass(HeavyArrowAbility.SECONDS + 0.05f);
        int most = 0;
        for (int i = 0; i < 120; i++) {
            world.update(TICK);
            most = Math.max(most, shots().size());
        }
        assertTrue(most > 0);
    }

    @Test
    void deepImpactDoublesTheHitOnTheFoeNearestTheMiddle() {
        learn(new DeepImpact(2));
        var middle = foe(8.2f, 10);
        var edge = foe(8, 10.7f);
        Abilities.HEAVY_ARROW.cast(world, archer, new Vector2(8, 10));
        pass(1);
        assertEquals(2 * HeavyArrowAbility.DAMAGE, lost(middle), 1e-3);
        assertEquals(HeavyArrowAbility.DAMAGE, lost(edge), 1e-3);
    }

    @Test
    void deepImpactWorksOnARainOfArrows() {
        var foe = foe(8, 10);
        Abilities.ARROW_RAIN.cast(world, archer, new Vector2(8, 10));
        pass(6);
        assertEquals(0, lost(foe) % ArrowRainAbility.DAMAGE, 1e-3);
        learn(new DeepImpact(2));
        ArrowRainAbility.rain(world, archer, new Vector2(8, 10), 0.01f, 1);
        pass(3);
        assertEquals(2 * ArrowRainAbility.DAMAGE, lost(foe), 1e-3);
    }

    @Test
    void firstShockDoublesOnlyTheFirstHitOfEachWireOnEachFoe() {
        learn(new FirstShock(2));
        var foe = foe(8, 10);
        world.spawn().addComponent(TransformComponent.class, new TransformComponent(8, 10, FLOOR))
            .addComponent(WireComponent.class, new WireComponent(archer, Combat.abilityHit(archer, 10),
                List.of(new Vector3(8, 8, FLOOR), new Vector3(8, 12, FLOOR)), false, 6, WireUpgrade.of(archer)));
        world.update(TICK);
        assertEquals(20, lost(foe), 1e-3);
        pass(TripwireAbility.EVERY);
        assertEquals(10, lost(foe), 1e-3);
        var late = foe(8, 11);
        world.update(TICK);
        assertEquals(20, lost(late), 1e-3);
    }
}
