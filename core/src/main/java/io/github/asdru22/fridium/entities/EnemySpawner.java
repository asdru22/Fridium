package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.ai.ChaseAIComponent;
import io.github.asdru22.fridium.components.combat.AttackerComponent;
import io.github.asdru22.fridium.components.combat.StrikeComponent;
import io.github.asdru22.fridium.components.combat.LevelComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.inventory.LootComponent;
import io.github.asdru22.fridium.components.progression.XpDropComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.HopComponent;
import io.github.asdru22.fridium.content.enemies.EnemyDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: turns an {@link EnemyDef} into a {@link Team#MONSTERS} enemy that chases its nearest foe and strikes
 * in melee, on a {@link Creature} body. Clients add its sprite and health bar.
 */
public final class EnemySpawner {
    private EnemySpawner() {
    }

    public static Entity spawn(World world, EnemyDef def, float f, float g) {
        var stats = def.newStats();
        var chase = def.chase();
        var hop = def.hop();
        var effects = new EffectsComponent();
        def.effects().forEach((effect, seconds) -> effects.apply(stats, effect, seconds));
        return Creature.spawn(world, def.look(), stats, effects, FacingComponent.Direction.DOWN_LEFT,
                f, g, Level.FLOOR_H)
            .addComponent(HopComponent.class, new HopComponent(hop.speed(), hop.maxStep()))
            .addComponent(ChaseAIComponent.class,
                new ChaseAIComponent(chase.speed(), chase.aggroRange(), chase.loseRange(), chase.stopDistance()))
            .addComponent(TeamComponent.class, new TeamComponent(Team.MONSTERS))
            .addComponent(AttackerComponent.class, new AttackerComponent(def.attackKind()))
            .addComponent(StrikeComponent.class, new StrikeComponent(def.strike()))
            .addComponent(LevelComponent.class, new LevelComponent(def.level()))
            .addComponent(LootComponent.class, new LootComponent(def.loot(), def.coins()))
            .addComponent(XpDropComponent.class, new XpDropComponent(def.xp()));
    }
}
