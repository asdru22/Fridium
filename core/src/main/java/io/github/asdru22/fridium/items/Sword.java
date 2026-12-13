package io.github.asdru22.fridium.items;

import io.github.asdru22.fridium.combat.AttackShape;
import io.github.asdru22.fridium.combat.Weapon;
import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

/** A 120-degree sweep. */
public final class Sword implements Weapon {
	private static final Source source = new Source.Item("Sword");
	private static final AttackShape shape = new AttackShape.Arc(120);

	@Override
	public Source source() {
		return source;
	}

	@Override
	public StatNode stats() {
		return setStats(
				StatNode.flat(Stat.RANGE, 1.5, source),
				StatNode.flat(Stat.KNOCKBACK, 0.4, source),
				// A swing every 0.3 s: under DamagePopup.MERGE_WINDOW, so quick hits add up in one damage number.
				StatNode.flat(Stat.ATTACK_SPEED, 1 / 0.3, source)
		);
	}

	@Override
	public AttackShape shape() {
		return shape;
	}
}
