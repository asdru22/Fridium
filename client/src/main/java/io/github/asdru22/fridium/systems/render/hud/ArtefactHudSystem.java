package io.github.asdru22.fridium.systems.render.hud;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.combat.Cooldowns;
import io.github.asdru22.fridium.components.ability.CooldownsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.looks.InventorySprites;
import io.github.asdru22.fridium.render.HudLayout;
import io.github.asdru22.fridium.render.HudTooltips;
import io.github.asdru22.fridium.render.PixelFont;
import io.github.asdru22.fridium.render.PixelKit;
import io.github.asdru22.fridium.render.RadialSlot;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.Descriptions;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Client side: draws each worn artefact right of the health and mana bars, one {@link RadialSlot} per artefact slot
 * where {@link HudLayout} places it, slot 2 right of slot 1, with the key that uses it in its bottom-right corner. An
 * active artefact's slot is wiped over its cooldown ({@link Cooldowns#artefact}) as the server reports it in the
 * own hero's {@link CooldownsComponent}; a passive one shows with no wipe. Its tooltip names it, lists the stats it
 * gives and says what else it does, with the own hero's numbers ({@link Descriptions}). Nothing for an empty slot.
 */
public final class ArtefactHudSystem implements GameSystem {
    /**
     * Key labels are drawn this much of the HUD's scale, rounded to whole window pixels per font pixel.
     */
    private static final float KEY_SCALE = 1 / 3f;
    /**
     * Opacity of the black box behind a key label.
     */
    private static final float KEY_BACK_ALPHA = 0.6f;
    private final PixelKit kit;
    private final Viewport viewport;
    private final Controls controls;
    /**
     * The player's items, as the server last reported them.
     */
    private final InventoryComponent inventory;
    /**
     * The player's stats, which an artefact's description names its numbers from.
     */
    private final Supplier<StatsComponent> stats;
    private final InventorySprites sprites;
    private final HudTooltips tooltips;

    public ArtefactHudSystem(PixelKit kit, Viewport viewport, Controls controls, InventoryComponent inventory,
                             Supplier<StatsComponent> stats, InventorySprites sprites, HudTooltips tooltips) {
        this.tooltips = tooltips;
        this.kit = kit;
        this.viewport = viewport;
        this.controls = controls;
        this.inventory = inventory;
        this.stats = stats;
        this.sprites = sprites;
    }

    @Override
    public void update(World world, float delta) {
        if (EquipSlot.ARTEFACTS.stream().allMatch(slot -> inventory.equipped(slot).isEmpty())) return;
        var cooldowns = world.firstWith(PlayerComponent.class, CooldownsComponent.class)
            .map(c -> c.cooldowns);
        int size = Iso.uiScale(viewport);
        var layout = new HudLayout(Gdx.graphics.getWidth() / size);
        kit.beginScreen();
        for (int i = 0; i < EquipSlot.ARTEFACTS.size(); i++) {
            var equipped = inventory.equipped(EquipSlot.ARTEFACTS.get(i));
            if (equipped.isEmpty()) continue;
            var artefact = equipped.get();
            float progress = artefact.def().activation() == null
                ? 0 : cooldowns.map(c -> c.fraction(Cooldowns.artefact(artefact.def().id()))).orElse(0f);
            var slot = layout.artefact(i);
            RadialSlot.draw(kit, sprites.item(artefact.def()), (slot.x() + 1) * size, (slot.y() + 1) * size, size,
                progress, 1);
            if (artefact.def().activation() != null) {
                drawKey(controls.label(Action.ARTEFACTS.get(i)), (slot.x() + slot.w()) * size, slot.y() * size, size);
            }
            if (tooltips.hovers(slot))
                tooltips.offer(slot, tooltip(artefact));
        }
        kit.batch().end();
        kit.batch().setColor(Color.WHITE);
    }

    /**
     * The name of {@code artefact}, the stats it gives, a line each, and what it does beyond them, if anything.
     */
    private List<String> tooltip(ItemInstance artefact) {
        var lines = new ArrayList<String>();
        lines.add(Text.item(artefact.def()));
        for (var modifier : artefact.stats().modifiers()) lines.add(ItemTooltip.describe(modifier));
        if (artefact.def().described()) lines.add(Descriptions.of(artefact.description(), stats.get()));
        return lines;
    }

    /**
     * The key label, a third of the HUD's scale, on a translucent black box whose bottom-right corner is at
     * {@code right}, {@code bottom} in window pixels.
     */
    private void drawKey(String key, int right, int bottom, int size) {
        int scale = Math.max(1, Math.round(size * KEY_SCALE));
        int w = kit.font().width(key) * scale, h = PixelFont.HEIGHT * scale;
        int x = right - w - scale;
        kit.rect(Color.BLACK, KEY_BACK_ALPHA, x - scale, bottom, w + 2 * scale, h + 2 * scale);
        kit.text(key, x, bottom + scale, scale, Color.WHITE, 1);
    }
}
