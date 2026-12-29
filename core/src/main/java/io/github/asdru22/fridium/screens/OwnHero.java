package io.github.asdru22.fridium.screens;

import io.github.asdru22.fridium.combat.AttackMirror;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.progression.CoinCounterComponent;
import io.github.asdru22.fridium.components.progression.ProgressViewComponent;
import io.github.asdru22.fridium.components.progression.XpCounterComponent;
import io.github.asdru22.fridium.content.heroes.HeroDef;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.progression.HeroClass;

/**
 * What the client knows of the hero it plays, whether or not it has a body: filled in as the server reports it, read by
 * the HUD and the windows.
 */
final class OwnHero {
    final HeroDef def;
    /**
     * The server reports the points and unlocked skills; the tree itself both sides know from the hero class.
     */
    final SkillsComponent skills;
    /**
     * Empty until the server reports the player's items.
     */
    final InventoryComponent items;
    /**
     * Unknown until the server reports the player's level and XP.
     */
    final ProgressViewComponent progress = new ProgressViewComponent();
    /**
     * Where coins the hero takes fly to, placed by the coin HUD.
     */
    final CoinCounterComponent coins = new CoinCounterComponent();
    /**
     * XP the specks have yet to carry to the hero.
     */
    final XpCounterComponent xp = new XpCounterComponent();
    final AttackMirror attack = new AttackMirror();

    OwnHero(HeroClass hero) {
        def = Heroes.of(hero);
        skills = new SkillsComponent(SkillTrees.of(hero), 0);
        items = new InventoryComponent(hero);
    }

    /**
     * Its stats with the skills and items the server last reported, for descriptions to name its numbers.
     */
    StatsComponent stats() {
        return Hero.stats(def, skills, items);
    }
}
