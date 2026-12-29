package io.github.asdru22.fridium.systems.physics;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.components.physics.JumpComponent;
import io.github.asdru22.fridium.content.heroes.HeroDef;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.physics.Movement;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.start.HeroStart;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MovementStatsSystemTest {
    @Test
    void aHeroMovesWithItsSpeedStats() {
        var world = new World().addSystem(new MovementStatsSystem());
        var hero = Hero.spawn(world, Heroes.PALADIN, 1, 1,
            new SkillsComponent(SkillTrees.of(HeroClass.PALADIN), SkillTrees.START_POINTS),
            HeroStart.basic(HeroClass.PALADIN).newInventory());
        var params = Movement.Params.of(hero);
        assertEquals(Heroes.PALADIN.stats().get(Stat.MOVE_SPEED).floatValue(), params.speed(), 1e-6f,
            "spawns with the base stats");
        assertEquals(HeroDef.JUMP_STRENGTH, params.jumpSpeed(), 1e-6f);

        hero.getComponent(StatsComponent.class).orElseThrow().with(Stat.MOVE_SPEED, 6).with(Stat.JUMP_STRENGTH, 12)
            .with(Stat.AIR_JUMPS, 1);
        world.update(0.05f);
        assertEquals(6, hero.getComponent(WasdMovementComponent.class).orElseThrow().speed, 1e-6f);
        assertEquals(12, hero.getComponent(JumpComponent.class).orElseThrow().speed, 1e-6f);
        assertEquals(0, params.airJumps(), "none of its own");
        assertEquals(1, Movement.Params.of(hero).airJumps());
    }
}
