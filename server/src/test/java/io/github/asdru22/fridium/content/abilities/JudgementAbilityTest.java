package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.ability.JudgementComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol.CastResult.Outcome;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.ability.JudgementSystem;
import io.github.asdru22.fridium.systems.combat.EffectSystem;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class JudgementAbilityTest {
    private final World world = new World().addSystem(new EffectSystem()).addSystem(new JudgementSystem());
    private final Entity caster = actor(Team.HEROES, 0, 0);

    private Entity actor(Team team, float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(StatsComponent.class, new StatsComponent())
            .addComponent(EffectsComponent.class, new EffectsComponent())
            .addComponent(TeamComponent.class, new TeamComponent(team));
    }

    private static double taken(Entity e) {
        return e.getComponent(StatsComponent.class).orElseThrow().value(Stat.DAMAGE_TAKEN);
    }

    private void cast(float f, float g) {
        Abilities.JUDGEMENT.cast(world, caster, new Vector3(f, g, Level.FLOOR_H));
    }

    @Test
    void marksTheFoeNearestTheCursorOnly() {
        var near = actor(Team.MONSTERS, 3, 0);
        var other = actor(Team.MONSTERS, 4, 0);
        var ally = actor(Team.HEROES, 3, 0.1f);
        cast(3, 0.1f);
        assertEquals(20, taken(near));
        assertEquals(0, taken(other));
        assertEquals(0, taken(ally));
    }

    @Test
    void markingAnotherEndsTheFirstMark() {
        var first = actor(Team.MONSTERS, 2, 0);
        var second = actor(Team.MONSTERS, 0, 5);
        cast(2, 0);
        cast(0, 5);
        assertEquals(0, taken(first));
        assertEquals(20, taken(second));
        assertSame(second, caster.getComponent(JudgementComponent.class).orElseThrow().marked);
    }

    @Test
    void refusedWithNoFoeNearTheCursorOrWithinReach() {
        actor(Team.MONSTERS, 3, 0);
        actor(Team.MONSTERS, JudgementAbility.RANGE + 1, 0);
        var refused = Optional.of(Outcome.NO_TARGET);
        assertEquals(refused, Abilities.JUDGEMENT.refuse(world, caster, new Vector3(3, 3, Level.FLOOR_H)));
        assertEquals(refused, Abilities.JUDGEMENT.refuse(world, caster, new Vector3(JudgementAbility.RANGE + 1, 0, Level.FLOOR_H)));
        assertEquals(Optional.empty(), Abilities.JUDGEMENT.refuse(world, caster, new Vector3(3, 1, Level.FLOOR_H)));
    }

    @Test
    void forgottenWhenTheFoeDiesOrTheMarkRunsOut() {
        var foe = actor(Team.MONSTERS, 2, 0);
        cast(2, 0);
        world.update(JudgementAbility.SECONDS - 1);
        assertTrue(caster.hasComponent(JudgementComponent.class));
        world.update(2);
        assertFalse(caster.hasComponent(JudgementComponent.class), "ran out");

        cast(2, 0);
        foe.getComponent(HealthComponent.class).orElseThrow().set(0);
        world.update(0.1f);
        assertFalse(caster.hasComponent(JudgementComponent.class), "died");
    }
}
