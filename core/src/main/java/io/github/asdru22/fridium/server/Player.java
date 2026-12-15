package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.HeroClass;

/**
 * A player in a started game: name and hero from the {@link Room}, skills and items, which outlive each hero and each
 * {@link Match}, and the hero it plays in the current match, null before it entered one.
 */
final class Player {
    final String name;
    final HeroClass kind;
    final SkillsComponent skills;
    final InventoryComponent inventory;
    Entity hero;

    /**
     * @param fullKit true for the test kit: every item (the first usable per slot worn), every skill unlocked and
     *                {@link SkillTrees#START_POINTS} skill points; false for the basic one: only a weapon and no skill points
     */
    Player(String name, HeroClass kind, boolean fullKit) {
        this.name = name;
        this.kind = kind;
        this.skills = new SkillsComponent(SkillTrees.of(kind), fullKit ? SkillTrees.START_POINTS : 0);
        if (fullKit) skills.unlockAll();
        this.inventory = fullKit ? InventoryComponent.starter(kind) : InventoryComponent.basic(kind);
    }
}
