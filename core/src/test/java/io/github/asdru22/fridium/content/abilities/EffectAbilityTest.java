package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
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
    void aMissingDurationIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> EffectAbility.builder("test", Effects.STRENGTH).build());
    }
}
