package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.render.EffectIconsComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EffectSprites;
import io.github.asdru22.fridium.render.HudLayout;
import io.github.asdru22.fridium.render.HudTooltips;
import io.github.asdru22.fridium.render.RadialSlot;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;

import java.util.List;

/**
 * Client side: draws the own hero's {@link EffectIconsComponent} left of the health and mana bars, as a grid of
 * {@link RadialSlot}s placed by {@link HudLayout}, each with a tooltip. Other entities' effects are drawn under them by
 * {@link EffectIconSystem}.
 */
public final class EffectHudSystem implements GameSystem {
    private final PixelKit kit;
    private final Viewport viewport;
    private final EffectSprites sprites;
    private final HudTooltips tooltips;

    public EffectHudSystem(PixelKit kit, Viewport viewport, EffectSprites sprites, HudTooltips tooltips) {
        this.tooltips = tooltips;
        this.kit = kit;
        this.viewport = viewport;
        this.sprites = sprites;
    }

    @Override
    public void update(World world, float delta) {
        var icons = world.first(PlayerComponent.class)
            .flatMap(player -> player.getComponent(EffectIconsComponent.class)).orElse(null);
        if (icons == null || icons.size() == 0) return;
        int size = Iso.uiScale(viewport);
        var layout = new HudLayout(Gdx.graphics.getWidth() / size);
        kit.beginScreen();
        for (int i = 0; i < icons.size(); i++) {
            var slot = layout.effect(i);
            RadialSlot.draw(kit, sprites.icon(icons.effect(i)), (slot.x() + 1) * size, (slot.y() + 1) * size, size,
                icons.progress(i), 1);
            var effect = icons.effect(i);
            var seconds = Integer.toString((int) Math.ceil(icons.secondsLeft(i)));
            tooltips.offer(slot, List.of(Text.get(Txt.HUD_EFFECT_TOOLTIP, Text.effect(effect), seconds),
                Text.effectDescription(effect)));
        }
        kit.batch().end();
        kit.batch().setColor(Color.WHITE);
    }
}
