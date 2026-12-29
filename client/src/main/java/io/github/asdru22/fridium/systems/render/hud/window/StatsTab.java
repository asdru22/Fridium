package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.scenes.scene2d.Actor;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.systems.render.hud.StatLines;
import io.github.asdru22.fridium.systems.render.hud.WindowTab;
import io.github.asdru22.fridium.ui.stage.UiSkin;
import io.github.asdru22.fridium.ui.stage.WheelPane;

/**
 * Client side: the character window's stat sheet, every stat that is not 0 ({@link StatSheet}), worked out from the
 * hero, its unlocked skills and worn items as the server last reported them ({@link Hero#stats}), so timed effects do
 * not show. Scrolls when it does not fit.
 */
public final class StatsTab implements WindowTab {
    private final Actor page;

    public StatsTab(UiSkin skin, SkillsComponent skills, InventoryComponent inventory) {
        var hero = Heroes.of(inventory.hero());
        page = new WheelPane(skin, new StatSheet(skin, () -> StatLines.of(Hero.stats(hero, skills, inventory))));
    }

    @Override
    public Txt title() {
        return Txt.WINDOW_STATS;
    }

    @Override
    public Action key() {
        return null;
    }

    @Override
    public Actor actor() {
        return page;
    }
}
