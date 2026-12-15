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

    Player(String name, HeroClass kind) {
        this.name = name;
        this.kind = kind;
        this.skills = new SkillsComponent(SkillTrees.of(kind), SkillTrees.START_POINTS);
        this.inventory = InventoryComponent.starter(kind);
    }
}
