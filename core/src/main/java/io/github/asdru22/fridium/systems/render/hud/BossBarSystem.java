package io.github.asdru22.fridium.systems.render.hud;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.render.BossBarComponent;
import io.github.asdru22.fridium.components.render.EffectIconsComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.looks.EffectSprites;
import io.github.asdru22.fridium.render.BossBarLayout;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.render.PixelKit;
import io.github.asdru22.fridium.render.RadialSlot;
import io.github.asdru22.fridium.text.Text;

/**
 * Client side: draws the name, the health and the effects of every {@link BossBarComponent} at the top centre of the
 * window, for as long as the boss is in the room, near or far. Its effects tell whether it is armored, stunned or
 * enraged. Placed by {@link BossBarLayout}; sizes are in game pixels, drawn as whole screen pixels like the other HUD.
 */
public final class BossBarSystem implements GameSystem {
    private final PixelKit kit;
    private final Viewport viewport;
    private final EffectSprites sprites;

    public BossBarSystem(PixelKit kit, Viewport viewport, EffectSprites sprites) {
        this.kit = kit;
        this.viewport = viewport;
        this.sprites = sprites;
    }

    @Override
    public void update(World world, float delta) {
        if (world.first(BossBarComponent.class).isEmpty()) return;
        int size = Iso.uiScale(viewport);
        var layout = new BossBarLayout(Gdx.graphics.getWidth() / size, Gdx.graphics.getHeight() / size);
        int[] row = {0};
        kit.beginScreen();
        world.eachEntity(BossBarComponent.class, HealthComponent.class, (e, bar, health) -> {
            int i = row[0]++;
            bar.update(delta, health.fraction());
            var name = Text.enemy(bar.boss);
            int x = (layout.width() - Math.round(kit.font().width(name))) / 2;
            kit.text(name, x * size, layout.name(i) * size, size, Color.WHITE, 1);
            var r = layout.bar(i);
            kit.bar((r.x() + 1) * size, (r.y() + 1) * size, (r.w() - 2) * size, (r.h() - 2) * size, size, size,
                health.fraction(), bar.trail(), Palette.BAR_BACK, Palette.HEALTH, 1);
            e.getComponent(EffectIconsComponent.class).ifPresent(icons -> {
                for (int n = 0; n < icons.size(); n++) {
                    var slot = layout.effect(i, n, icons.size());
                    RadialSlot.draw(kit, sprites.icon(icons.effect(n)), (slot.x() + 1) * size, (slot.y() + 1) * size, size,
                        icons.progress(n), 1);
                }
            });
        });
        kit.batch().end();
        kit.batch().setColor(Color.WHITE);
    }
}
