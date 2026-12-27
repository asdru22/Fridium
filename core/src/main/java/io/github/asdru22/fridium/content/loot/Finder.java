package io.github.asdru22.fridium.content.loot;

import io.github.asdru22.fridium.content.heroes.HeroDef;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Whom loot is rolled for, and where. Every player rolls its own.
 *
 * @param hero  the hero it plays: weapons and armor that suit it come up more often ({@link LootPool})
 * @param luck  its hero's {@link Stat#LUCK}
 * @param place where it is found
 */
public record Finder(HeroDef hero, double luck, LootPlace place) {
}
