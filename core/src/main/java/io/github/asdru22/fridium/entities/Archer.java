package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.abilities.ArrowRainAbility;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.Abilities;
import io.github.asdru22.fridium.components.Attacker;
import io.github.asdru22.fridium.components.RangedAttack;
import io.github.asdru22.fridium.components.Stats;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.items.Bow;
import io.github.asdru22.fridium.stats.Stat;

/**
 * A player character that shoots arrows toward the mouse on left click. Frailer than the {@link Warrior}. Casts
 * {@link ArrowRainAbility} with left, right, right.
 */
public final class Archer {
	private Archer() {
	}

	public static Entity spawn(World world, CharacterSprites sprites, float f, float g) {
		var stats = new Stats()
				.with(Stat.MAX_HEALTH, 70)
				.with(Stat.DAMAGE, 8)
				.with(Stat.CRIT_CHANCE, 0.3)
				.with(Stat.CRIT_MULTIPLIER, 2)
				.with(Stat.MAX_MANA, 100)
				.with(Stat.MANA_REGEN, 5);
		// The bow's stats set how far arrows fly, how hard they push and how fast they are shot.
		stats.equip(new Bow());
		return Hero.spawn(world, stats, new Attacker(Hit.Kind.RANGED), sprites.visual(CharacterSprites.ARCHER), f, g)
				// Arrows fly at 16 tiles per second.
				.addComponent(RangedAttack.class, new RangedAttack(16))
				.addComponent(Abilities.class, new Abilities().bind("RRR", new ArrowRainAbility()));
	}
}
