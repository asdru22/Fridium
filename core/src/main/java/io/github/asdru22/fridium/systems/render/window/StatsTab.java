package io.github.asdru22.fridium.systems.render.window;

import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.heroes.HeroDef;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.systems.render.StatsPanel;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ui.GamePixels;

/**
 * Client side: the character window's stat sheet, every stat that is not 0 ({@link StatsPanel}), worked out from the
 * hero, its unlocked skills and worn items as the server last reported them ({@link Hero#stats}), so timed effects do
 * not show. Centred at the top of its area.
 */
public final class StatsTab implements WindowTab {
    private final HeroDef hero;
    private final SkillsComponent skills;
    private final InventoryComponent inventory;
    private final StatsPanel stats;

    public StatsTab(GamePixels canvas, SkillsComponent skills, InventoryComponent inventory) {
        this.hero = Heroes.of(inventory.hero());
        this.skills = skills;
        this.inventory = inventory;
        this.stats = new StatsPanel(canvas);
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
    public void draw(World world, float delta, Area area) {
        stats.set(Hero.stats(hero, skills, inventory));
        stats.draw(area.x() + Math.max(0, (area.w() - stats.width()) / 2), area.top());
    }
}
