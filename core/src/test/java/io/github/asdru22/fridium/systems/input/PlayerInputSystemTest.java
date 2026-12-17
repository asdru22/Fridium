package io.github.asdru22.fridium.systems.input;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.content.abilities.Ability;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.CooldownsComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol.CastResult.Outcome;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.ability.CooldownSystem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlayerInputSystemTest {
    private static final Level LEVEL = Level.parse(
        "#####",
        "#P..#",
        "#####");
    private static final String COMBO = "RRL";

    private final World world = new World()
        .addSystem(new CooldownSystem())
        .addSystem(new PlayerInputSystem(LEVEL));
    private int casts;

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
            public String name() {
                return "Test";
            }

            @Override
            public double manaCost() {
                return mana;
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
