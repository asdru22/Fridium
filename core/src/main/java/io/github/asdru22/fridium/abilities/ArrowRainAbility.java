package io.github.asdru22.fridium.abilities;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.ability.ArrowRainComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.AreaIndicatorComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
/**
 * Rains {@link #ARROWS} arrows from the sky onto random spots within {@link #RADIUS} tiles of the cursor, marked by a
 * red circle on the floor until the last one lands. Each arrow hits like a shot from the caster's bow.
 */
public final class ArrowRainAbility implements Ability {
	public static final int ARROWS = 15;
	/** Radius of the area, in tiles. */
	public static final float RADIUS = 1.5f;
	/** Seconds between arrows. */
	private static final float INTERVAL = 0.06f;
	private static final double COST = 3;

	@Override
	public String name() {
		return "Arrow Rain";
	}

	@Override
	public double manaCost() {
		return COST;
	}

	@Override
	public void cast(World world, Entity caster, Vector2 target) {
		float knockback = caster.getComponent(StatsComponent.class).map(s -> s.value(Stat.KNOCKBACK)).orElse(0.0).floatValue();
		world.spawn()
				.addComponent(TransformComponent.class, new TransformComponent(target.x, target.y, PhysicsSystem.FLOOR_H))
				.addComponent(ArrowRainComponent.class, new ArrowRainComponent(caster, ARROWS, RADIUS, INTERVAL, knockback))
				.addComponent(AreaIndicatorComponent.class, new AreaIndicatorComponent(RADIUS));
	}
}
