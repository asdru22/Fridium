package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.stats.Equippable;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

public final class StatsComponent implements Component {
	private final Map<Stat, Double> base = new EnumMap<>(Stat.class);
	private final StatNode root = StatNode.group();
	private final StatNode equipment = StatNode.group();
	private final StatNode effects = StatNode.group();

	public StatsComponent() {
		root.addChild(equipment);
		root.addChild(effects);
	}

	public StatsComponent with(Stat stat, double value) {
		base.put(stat, value);
		return this;
	}

	public Optional<Double> get(Stat stat) {
		return Optional.ofNullable(base.get(stat)).map(b -> root.evaluate(stat, b));
	}

	/**
	 * Evaluates a stat even when there is no base value for it (base 0), so equipment alone can grant stats such
	 * as {@link Stat#RANGE} or {@link Stat#KNOCKBACK}.
	 */
	public double value(Stat stat) {
		return root.evaluate(stat, base.getOrDefault(stat, 0.0));
	}

	public void equip(Equippable e) {
		equipment.addChild(e.stats());
	}

	public void unequip(Equippable e) {
		root.removeAllFrom(e.source());
	}

	public Optional<Double> damage(boolean crit) {
		return Optional.ofNullable(base.get(Stat.DAMAGE)).map(b -> root.damage(b, base.getOrDefault(Stat.CRIT_MULTIPLIER, 1.0), crit));
	}

	/**
	 * Damage of an ability that deals {@code abilityBase} flat damage, through {@link Stat#ABILITY_DAMAGE}. With no
	 * base value or modifiers for that stat, this is {@code abilityBase}.
	 */
	public double abilityDamage(double abilityBase) {
		return root.evaluate(Stat.ABILITY_DAMAGE, abilityBase + base.getOrDefault(Stat.ABILITY_DAMAGE, 0.0));
	}

	public StatNode root() {
		return root;
	}

	public StatNode equipment() {
		return equipment;
	}

	public StatNode effects() {
		return effects;
	}

	public void printStats() {
		base.forEach((stat, value) ->
				System.out.printf("%s %.1f%n", stat, root.evaluate(stat, value)));
	}
}
