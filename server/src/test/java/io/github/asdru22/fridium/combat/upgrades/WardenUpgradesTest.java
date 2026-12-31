package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.spawn.TotemSpawner;
import io.github.asdru22.fridium.combat.totems.ShieldAllies;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.JudgementComponent;
import io.github.asdru22.fridium.components.ability.SanctuaryComponent;
import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.components.combat.AbsorbComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.InvulnerableComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.abilities.AbilityUpgrade;
import io.github.asdru22.fridium.content.abilities.JudgementAbility;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.totems.TotemBoost;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.ability.JudgementSystem;
import io.github.asdru22.fridium.systems.ability.SanctuarySystem;
import io.github.asdru22.fridium.systems.ability.TotemSystem;
import io.github.asdru22.fridium.systems.combat.AbsorbSystem;
import io.github.asdru22.fridium.systems.combat.DeathSystem;
import io.github.asdru22.fridium.systems.combat.EffectRuleSystem;
import io.github.asdru22.fridium.systems.combat.EffectSystem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Each upgrade of the paladin's Warden, alone, on systems in the order of a match.
 */
class WardenUpgradesTest {
    private static final Hit FATAL = new Hit(10_000, false, Hit.Kind.MELEE);
    private static final Sanctuary SANCTUARY = new Sanctuary(new ShieldAllies(Effects.SHIELDED, 1.5f));

    private final HitResolver hits = new HitResolver(new SplittableRandom(1));
    private final World world = new World().addSystem(new SanctuarySystem()).addSystem(new EffectRuleSystem())
        .addSystem(new EffectSystem()).addSystem(new AbsorbSystem()).addSystem(new TotemSystem(hits))
        .addSystem(new JudgementSystem()).addSystem(new DeathSystem());
    private final Entity paladin = hero(0, 0);

    /**
     * Any ally or foe without a player, such as a pet.
     */
    private Entity actor(Team team, float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(StatsComponent.class, new StatsComponent().with(Stat.MAX_HEALTH, 100))
            .addComponent(EffectsComponent.class, new EffectsComponent())
            .addComponent(PerksComponent.class, new PerksComponent(List.of()))
            .addComponent(AbilitiesComponent.class, new AbilitiesComponent())
            .addComponent(TeamComponent.class, new TeamComponent(team));
    }

    private Entity hero(float f, float g) {
        return actor(Team.HEROES, f, g).addComponent(PlayerComponent.class, new PlayerComponent());
    }

    private void learn(AbilityUpgrade upgrade) {
        paladin.getComponent(AbilitiesComponent.class).orElseThrow().upgrade(upgrade);
    }

    private void plant() {
        Abilities.MENDING_TOTEM.cast(world, paladin, new Vector3());
    }

    private Entity totem() {
        return world.first(TotemComponent.class).orElseThrow();
    }

    private static HealthComponent health(Entity e) {
        return e.getComponent(HealthComponent.class).orElseThrow();
    }

    private static StatsComponent stats(Entity e) {
        return e.getComponent(StatsComponent.class).orElseThrow();
    }

    private static void move(Entity e, float f) {
        e.getComponent(TransformComponent.class).orElseThrow().pos.x = f;
    }

    private void run(float seconds) {
        for (float t = 0; t < seconds - 1e-4f; t += 0.25f) world.update(0.25f);
    }

    /**
     * Lands a hit that kills {@code e} unless something saves it; whether it lives.
     */
    private boolean outlivesFatal(Entity e) {
        e.removeComponent(InvulnerableComponent.class);
        hits.land(actor(Team.MONSTERS, 50, 50), e, FATAL, new Vector2(1, 0), 0);
        return !health(e).isDead();
    }

    @Test
    void mendingHealsAtTheTotemsPower() {
        stats(paladin).with(Stat.TOTEM_POWER, 50);
        health(paladin).set(50);
        plant();
        run(1);
        assertEquals(56, health(paladin).current(), 1e-4);
        assertFalse(paladin.hasComponent(AbsorbComponent.class), "no shield without Overflow");
    }

    @Test
    void lastLightDoublesHealingOnlyForTheBadlyHurt() {
        learn(new LastLight(0.4, 2));
        var fine = hero(1, 0);
        health(paladin).set(39);
        health(fine).set(40);
        plant();
        run(1);
        assertEquals(47, health(paladin).current(), 1e-4);
        assertEquals(44, health(fine).current(), 1e-4);
    }

    @Test
    void overflowTurnsOnlyWhatIsTooMuchIntoAShieldUpToItsCap() {
        learn(new Overflow(0.1, 5));
        health(paladin).set(97);
        plant();
        run(1);
        assertEquals(100, health(paladin).current(), 1e-4);
        assertEquals(1, shield(paladin), 1e-4);
        run(1);
        assertEquals(5, shield(paladin), 1e-4);
        run(4);
        assertEquals(10, shield(paladin), 1e-4, "a tenth of max health at most");

        move(paladin, 20);
        run(4);
        assertTrue(paladin.hasComponent(AbsorbComponent.class));
        run(1.25f);
        assertFalse(paladin.hasComponent(AbsorbComponent.class), "gone some seconds after leaving");
    }

    private static double shield(Entity e) {
        return e.getComponent(AbsorbComponent.class).orElseThrow().amount;
    }

    @Test
    void totemsGetNeitherHealingNorAShield() {
        learn(new Overflow(0.1, 5));
        learn(SANCTUARY);
        stats(paladin).with(Stat.TOTEM_COUNT, 1);
        plant();
        plant();
        run(5);
        world.eachEntity(TotemComponent.class, (e, totem) -> {
            assertEquals(25, health(e).current(), 1e-3, "only worn down");
            assertFalse(e.hasComponent(AbsorbComponent.class));
            assertFalse(e.hasComponent(EffectsComponent.class));
        });
    }

    @Test
    void sanctuaryAlsoShields() {
        learn(SANCTUARY);
        plant();
        run(1);
        assertEquals(5, stats(paladin).value(Stat.DEFENSE));
        run(3);
        assertEquals(5, stats(paladin).value(Stat.DEFENSE), "renewed before it runs out");
    }

    @Test
    void sanctuarySavesOneHeroOnce() {
        learn(SANCTUARY);
        var friend = hero(1, 0);
        plant();
        run(0.25f);
        assertTrue(outlivesFatal(paladin));
        assertEquals(1, health(paladin).current());
        assertFalse(outlivesFatal(friend), "spent in the same tick");
        run(0.25f);
        assertFalse(outlivesFatal(paladin));
    }

    @Test
    void sanctuarySavesNobodyOutsideAndNoPets() {
        learn(SANCTUARY);
        var pet = actor(Team.HEROES, 1, 0);
        var foe = actor(Team.MONSTERS, 1, 1).addComponent(PlayerComponent.class, new PlayerComponent());
        plant();
        run(0.25f);
        assertFalse(outlivesFatal(pet));
        assertTrue(foe.getComponent(PerksComponent.class).orElseThrow().all().isEmpty(), "not for foes");

        move(paladin, Totems.MENDING.reach().width() + 1);
        run(0.25f);
        assertFalse(outlivesFatal(paladin), "it left the dome");
        assertFalse(totem().getComponent(SanctuaryComponent.class).orElseThrow().spent);
    }

    @Test
    void sanctuaryEndsWithItsTotem() {
        learn(SANCTUARY);
        plant();
        run(0.25f);
        health(totem()).set(0);
        run(0.25f);
        assertFalse(outlivesFatal(paladin));
    }

    @Test
    void twoSanctuariesSaveTwice() {
        learn(SANCTUARY);
        stats(paladin).with(Stat.TOTEM_COUNT, 1);
        plant();
        plant();
        run(0.25f);
        assertTrue(outlivesFatal(paladin));
        assertTrue(outlivesFatal(paladin));
        assertFalse(outlivesFatal(paladin));
    }

    @Test
    void aTotemKeepsItsUpgradesWithoutItsOwner() {
        learn(new LastLight(0.4, 2));
        var friend = hero(1, 0);
        health(friend).set(10);
        plant();
        world.despawn(paladin);
        run(1);
        assertEquals(18, health(friend).current(), 1e-4);
    }

    @Test
    void artefactsTotemsGetNoUpgrades() {
        learn(SANCTUARY);
        TotemSpawner.plant(world, Totems.SHIELD, paladin, "artefact.test", TotemBoost.NONE);
        assertFalse(totem().hasComponent(SanctuaryComponent.class));
        assertEquals(List.of(), totem().getComponent(TotemComponent.class).orElseThrow().upgrades);
    }

    @Test
    void sharedVigilProtectsNearbyAlliesWhileBraced() {
        learn(new SharedVigil(new Sphere(3)));
        var near = hero(2, 0);
        var far = hero(4, 0);
        var foe = actor(Team.MONSTERS, 1, 0);
        run(0.25f);
        assertEquals(0, taken(near), "not without Brace");

        Abilities.BRACE.cast(world, paladin, new Vector3());
        world.update(0.1f);
        assertEquals(-15, taken(near));
        for (var e : new Entity[]{far, foe, paladin}) assertEquals(0, taken(e));
        // Finer than run(): the vigil only just outlasts one of its ticks.
        for (int i = 0; i < 48; i++) world.update(0.1f);
        assertEquals(-15, taken(near), "for as long as Brace lasts");
        run(1);
        assertEquals(0, taken(near));
    }

    private static double taken(Entity e) {
        return stats(e).value(Stat.DAMAGE_TAKEN);
    }

    @Test
    void theMarkJumpsToTheNearestFoeWithinReachWhenItsFoeDies() {
        learn(new PassingJudgement(new Sphere(6)));
        var first = actor(Team.MONSTERS, 3, 0);
        var far = actor(Team.MONSTERS, 8, 0);
        var near = actor(Team.MONSTERS, 5, 0);
        JudgementAbility.mark(paladin, first);
        run(JudgementAbility.SECONDS - 1);
        health(first).set(0);
        run(0.25f);
        assertEquals(20, taken(near));
        assertEquals(0, taken(far));
        assertSame(near, paladin.getComponent(JudgementComponent.class).orElseThrow().marked);
        run(JudgementAbility.SECONDS - 1);
        assertEquals(20, taken(near), "for its full time");

        run(2);
        assertEquals(0, taken(near));
        assertEquals(0, taken(far), "a mark that runs out does not jump");
        assertFalse(paladin.hasComponent(JudgementComponent.class));
    }

    @Test
    void theMarkEndsWithNoFoeInReachOrWithoutTheUpgrade() {
        var first = actor(Team.MONSTERS, 3, 0);
        var near = actor(Team.MONSTERS, 5, 0);
        JudgementAbility.mark(paladin, first);
        health(first).set(0);
        run(0.25f);
        assertEquals(0, taken(near), "no upgrade");

        learn(new PassingJudgement(new Sphere(6)));
        actor(Team.MONSTERS, 12, 0);
        JudgementAbility.mark(paladin, near);
        health(near).set(0);
        run(0.25f);
        assertFalse(paladin.hasComponent(JudgementComponent.class));
    }
}
