package io.github.asdru22.fridium.stats;

public interface Equippable {
	Source source();

	StatNode stats();

	default StatNode setStats(StatNode... stats) {
		var n = StatNode.empty();
		for (var stat : stats) {
			n.addChild(stat);
		}
		return n;
	}
}