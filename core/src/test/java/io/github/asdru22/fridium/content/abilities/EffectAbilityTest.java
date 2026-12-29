package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EffectAbilityTest {
    private final World world = new World();

    private Entity actor(Team team, float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(team))
            .addComponent(StatsComponent.class, new StatsComponent())
            .addComponent(EffectsComponent.class, new EffectsComponent());
    }

    private static boolean strengthened(Entity e) {
        return e.getComponent(EffectsComponent.class).orElseThrow().active().stream()
            .anyMatch(a -> a.def == Effects.STRENGTH);
    }

    @Test
    void byDefaultOnlyTheCasterGetsTheEffect() {
        var caster = actor(Team.HEROES, 0, 0);
        var ally = actor(Team.HEROES, 1, 0);
        var ability = EffectAbility.builder("test", Effects.STRENGTH).duration(5).build();

        ability.cast(world, caster, new Vector2());

        assertTrue(strengthened(caster));
        assertFalse(strengthened(ally), "nearby ally left alone");
    }

    @Test
    void alliesWithinTheRadiusGetTheEffectButNotFoesOrFarAllies() {
        var caster = actor(Team.HEROES, 0, 0);
        var near = actor(Team.HEROES, 2, 0);
        var far = actor(Team.HEROES, 5, 0);
        var foe = actor(Team.MONSTERS, 1, 0);
        var ability = EffectAbility.builder("test", Effects.STRENGTH).duration(5).allies(3).build();

        ability.cast(world, caster, new Vector2());

        assertTrue(strengthened(caster), "caster included");
        assertTrue(strengthened(near));
        assertFalse(strengthened(far), "outside the radius");
        assertFalse(strengthened(foe), "other team");
        assertEquals(3, ability.args(new StatsComponent()).get("radius"));
    }

    @Test
    void theCastersStatsMakeItLongerAndStrongerForEveryone() {
        var caster = actor(Team.HEROES, 0, 0);
        var ally = actor(Team.HEROES, 1, 0);
        var stats = caster.getComponent(StatsComponent.class).orElseThrow()
            .with(Stat.BRACE_SECONDS, 2).with(Stat.BRACE_POWER, 20);
        var ability = EffectAbility.builder("test", Effects.STRENGTH).duration(5).allies(3)
            .secondsFrom(Stat.BRACE_SECONDS).powerFrom(Stat.BRACE_POWER).build();

        ability.cast(world, caster, new Vector2());

        for (var e : new Entity[]{caster, ally}) {
            var active = e.getComponent(EffectsComponent.class).orElseThrow().active().getFirst();
            assertEquals(7, active.duration());
            assertEquals(1.2f, active.power());
        }
        assertEquals(7, ability.args(stats).get("seconds"));
        assertEquals(30, ability.args(stats).get("damage"), 1e-4, "25% made a fifth stronger");
    }

    @Test
    void withoutNamedStatsItIsAsDefined() {
        var stats = new StatsComponent().with(Stat.BRACE_SECONDS, 2).with(Stat.BRACE_POWER, 20);
        var ability = EffectAbility.builder("test", Effects.STRENGTH).duration(5).build();
        assertEquals(5, ability.seconds(stats));
        assertEquals(1, ability.power(stats));
    }

    @Test
    void aMissingDurationIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> EffectAbility.builder("test", Effects.STRENGTH).build());
    }
}
