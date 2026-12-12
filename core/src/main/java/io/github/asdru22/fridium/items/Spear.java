package io.github.asdru22.fridium.items;

import io.github.asdru22.fridium.combat.AttackShape;
import io.github.asdru22.fridium.combat.Weapon;
import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

/** A narrow, long pierce that pushes harder than the {@link Sword}. */
public final class Spear implements Weapon {
	private static final Source source = new Source.Item("Spear");
	private static final AttackShape shape = new AttackShape.Line(0.6f);

	@Override
	public Source source() {
		return source;
	}

	@Override
	public StatNode stats() {
		return setStats(
				StatNode.flat(Stat.RANGE, 3, source),
				StatNode.flat(Stat.KNOCKBACK, 0.8, source)
		);
	}

	@Override
	public AttackShape shape() {
		return shape;
	}
}
