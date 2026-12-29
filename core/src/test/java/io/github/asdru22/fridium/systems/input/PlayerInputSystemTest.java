package io.github.asdru22.fridium.systems.input;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.content.abilities.Ability;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.CooldownsComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol.CastResult.Outcome;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.ability.CooldownSystem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class PlayerInputSystemTest {
    private static final Level LEVEL = Level.parse(
        "#####",
        "#P..#",
        "#####");
    private static final String COMBO = "RRL";

    /**
     * The mana of each cast told to the listener.
     */
    private final List<Double> paid = new ArrayList<>();
    private final World world = new World()
        .addSystem(new CooldownSystem())
        .addSystem(new PlayerInputSystem(LEVEL, (connection, mana) -> paid.add(mana)));
    private int casts;
    /**
     * What the test ability's {@link Ability#refuse} says.
     */
    private Optional<Outcome> refusal = Optional.empty();
    /**
     * Taken off the price of every cast after the first.
     */
    private double laterCut;

    /**
     * An ability costing {@code mana} with a cooldown of {@code cooldown} seconds, counting its casts.
     */
    private Ability ability(double mana, float cooldown) {
        return new Ability() {
            @Override
            public String id() {
                return "test";
            }

            @Override
            public double manaCost(StatsComponent stats) {
                return mana;
            }

            @Override
            public double price(Entity caster) {
                return casts == 0 ? mana : mana - laterCut;
            }

            @Override
            public Optional<Outcome> refuse(World world, Entity caster, Vector2 target) {
                return refusal;
            }

            @Override
            public float cooldown() {
                return cooldown;
            }

            @Override
            public void cast(World world, Entity caster, Vector2 target) {
                casts++;
            }
        };
    }

    private Entity hero(Ability ability) {
        return world.spawn()
            .addComponent(PlayerInputComponent.class, new PlayerInputComponent())
            .addComponent(AimComponent.class, new AimComponent())
            .addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(1))
            .addComponent(ManaComponent.class, new ManaComponent(100))
            .addComponent(CooldownsComponent.class, new CooldownsComponent())
            .addComponent(AbilitiesComponent.class, new AbilitiesComponent().bind(COMBO, ability));
    }

    private static void combo(Entity hero) {
        hero.getComponent(PlayerInputComponent.class).orElseThrow().combos.add(COMBO);
    }

    private static Outcome lastOutcome(Entity hero) {
        return hero.getComponent(PlayerInputComponent.class).orElseThrow().results.peek().outcome;
    }

    private static double mana(Entity hero) {
        return hero.getComponent(ManaComponent.class).orElseThrow().current();
    }

    @Test
    void aFreeCastNeedsNoMana() {
        var hero = hero(ability(0, 0));
        hero.getComponent(ManaComponent.class).orElseThrow().spend(100);
        combo(hero);
        world.update(0.1f);
        assertEquals(Outcome.CAST, lastOutcome(hero));

        hero.removeComponent(ManaComponent.class);
        combo(hero);
        world.update(0.1f);
        assertEquals(2, casts, "nor anything to hold it");
    }

    @Test
    void withoutTheManaNothingIsCast() {
        var hero = hero(ability(101, 2));
        combo(hero);
        world.update(0.1f);
        assertEquals(Outcome.NO_MANA, lastOutcome(hero));
        assertEquals(0, casts);
        assertEquals(100, mana(hero));
        assertEquals(List.of(), paid);
    }

    @Test
    void aRefusedCastCostsNothingAndStartsNoCooldown() {
        var hero = hero(ability(10, 2));
        refusal = Optional.of(Outcome.NO_TARGET);
        combo(hero);
        world.update(0.1f);
        assertEquals(Outcome.NO_TARGET, lastOutcome(hero));
        assertEquals(0, casts);
        assertEquals(100, mana(hero));
        assertEquals(List.of(), paid);

        refusal = Optional.empty();
        combo(hero);
        world.update(0.1f);
        assertEquals(1, casts, "ready at once");
    }

    /**
     * Two combos can arrive in one tick; the second must see what the first changed.
     */
    @Test
    void eachCastPaysItsOwnPriceEvenInOneTick() {
        var hero = hero(ability(30, 0));
        laterCut = 30;
        combo(hero);
        combo(hero);
        world.update(0.1f);
        assertEquals(2, casts);
        assertEquals(70, mana(hero));
        assertEquals(List.of(30.0, 0.0), paid, "statistics get what was paid");
    }

    @Test
    void aSecondCastInTheSameTickFindsTheCooldownStarted() {
        var hero = hero(ability(10, 2));
        combo(hero);
        combo(hero);
        world.update(0.1f);
        assertEquals(1, casts);
        assertEquals(Outcome.ON_COOLDOWN, lastOutcome(hero));
        assertEquals(90, mana(hero));
    }

    @Test
    void aCastOnCooldownIsRefusedUntilItRunsOut() {
        var hero = hero(ability(10, 2));
        combo(hero);
        world.update(0.1f);
        assertEquals(1, casts);
        assertEquals(Outcome.CAST, lastOutcome(hero));

        combo(hero);
        world.update(1);
        assertEquals(1, casts);
        assertEquals(Outcome.ON_COOLDOWN, lastOutcome(hero));
        assertEquals(90, hero.getComponent(ManaComponent.class).orElseThrow().current(), 1e-6,
            "a refused cast spends no mana");

        world.update(1);
        combo(hero);
        world.update(0.1f);
        assertEquals(2, casts, "ready again after 2 seconds");
    }

    @Test
    void cooldownReductionShortensAbilityCooldowns() {
        var hero = hero(ability(0, 2));
        hero.addComponent(StatsComponent.class, new StatsComponent().with(Stat.COOLDOWN_REDUCTION, 50));
        combo(hero);
        world.update(0.1f);
        assertEquals(1, hero.getComponent(CooldownsComponent.class).orElseThrow().cooldowns.total("test"), 1e-6);
    }

    @Test
    void anAbilityWithoutCooldownCastsEveryTime() {
        var hero = hero(ability(0, 0));
        combo(hero);
        combo(hero);
        world.update(0.1f);
        assertEquals(2, casts);
    }
}
