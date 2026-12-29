package io.github.asdru22.fridium.systems.render.hud;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.client.AttackBarStyle;
import io.github.asdru22.fridium.components.control.ChargeStateComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.hold.HoldStateComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.render.AttackBarLook;
import io.github.asdru22.fridium.combat.AttackMirror;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.render.PixelKit;
import io.github.asdru22.fridium.systems.render.shader.SpriteShader;
import io.github.asdru22.fridium.ui.Pointer;

import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Client side: draws the hero's cursor sprite centred on the mouse, outlined like the world's sprites, and,
 * while the attack cools down, a bar that fills until the {@link AttackMirror} is ready, placed by the chosen
 * {@link AttackBarStyle}'s {@link AttackBarLook}. The screen hides the system
 * cursor. Over a window or a thing in reach, the grab cursor takes the hero's place; over a door, a grave or a campfire
 * in reach, that thing's own cursor (door, locked door, revive, campfire), over an item about to be sold the sell cursor,
 * and while the player holds one the bar fills with the hold ({@link HoldStateComponent}) instead. It shows the charge of
 * a Light Beam in place of the cooldown ({@link ChargeStateComponent}). Sizes are in game pixels, drawn as whole screen pixels like the HUD. Add it last, so it is on top of the
 * windows too.
 */
public final class CursorSystem implements GameSystem, Disposable {

    private static final int PROGRESS_BAR_OFFSET = -1;

    private final PixelKit kit;
    private final Viewport viewport;
    private final IsoView view;
    /**
     * The attack bar style the player has chosen, asked each frame as the options may change it.
     */
    private final Supplier<AttackBarStyle> style;
    private final Vector2 feet = new Vector2();
    private final Pointer pointer;
    private final AtlasRegion aim, grab;
    /**
     * Whether a click now takes or opens what is under the mouse, or lands on a window.
     */
    private final BooleanSupplier grabbing;
    /**
     * The cursor of its own that what is under the mouse has, such as a door in reach or an item about to be sold;
     * empty over anything else.
     */
    private final Supplier<Optional<AtlasRegion>> special;
    private final AttackMirror attack;
    private final SpriteShader shader;

    public CursorSystem(PixelKit kit, Viewport viewport, IsoView view, Pointer pointer, AtlasRegion aim, AtlasRegion grab,
                        BooleanSupplier grabbing, Supplier<Optional<AtlasRegion>> special, AttackMirror attack,
                        Supplier<AttackBarStyle> style) {
        this.special = special;
        this.viewport = viewport;
        this.view = view;
        this.style = style;
        this.kit = kit;
        this.pointer = pointer;
        this.aim = aim;
        this.grab = grab;
        this.grabbing = grabbing;
        this.attack = attack;
        this.shader = new SpriteShader(kit.batch());
    }

    @Override
    public void update(World world, float delta) {
        int size = pointer.scale();
        boolean grabs = grabbing.getAsBoolean();
        var cursor = special.get().orElse(grabs ? grab : aim);
        // Bottom-left corner of the sprite's full frame, the mouse on its middle pixel.
        int x = Math.round(pointer.screenX()) - cursor.originalWidth / 2 * size;
        int y = Math.round(pointer.screenY()) - cursor.originalHeight / 2 * size;
        var batch = kit.batch();

        shader.begin();
        kit.beginScreen();
        shader.outline(cursor.getTexture());
        // The packer trims empty pixels: the offsets put what is left back in its place within the frame.
        batch.draw(cursor, x + cursor.offsetX * size, y + cursor.offsetY * size,
            cursor.getRegionWidth() * size, cursor.getRegionHeight() * size);
        batch.end();
        shader.end();

        float hold = hold(world);
        var fill = hold > 0 ? Optional.of(AttackBarLook.Fill.attack(hold)) : charge(world).or(this::cooldown);
        fill.ifPresent(shown -> {
            var frame = new AttackBarLook.Frame(size,
                x + (cursor.originalWidth - AttackBarLook.WIDTH) / 2 * size, y - (AttackBarLook.HEIGHT + PROGRESS_BAR_OFFSET) * size,
                // A hold shows its bar even under a hold cursor, which OnCursor would otherwise skip.
                grabs && hold <= 0, heroFeet(world).orElse(null));
            kit.beginScreen();
            style.get().look().draw(kit, frame, shown);
            batch.end();
        });
        batch.setColor(Color.WHITE);
    }

    /**
     * The cooldown of the attack; empty once it is ready.
     */
    private Optional<AttackBarLook.Fill> cooldown() {
        float readiness = attack.readiness();
        return readiness < 1 ? Optional.of(AttackBarLook.Fill.attack(readiness)) : Optional.empty();
    }

    /**
     * The Light Beam the own hero charges, full or not; empty while it charges none.
     */
    private static Optional<AttackBarLook.Fill> charge(World world) {
        return world.firstWith(PlayerComponent.class, ChargeStateComponent.class)
            .map(charge -> AttackBarLook.Fill.charge(charge.fill));
    }

    /**
     * How far the own player's hold on a door or a grave is, or 0 while it holds none.
     */
    private static float hold(World world) {
        return world.firstWith(PlayerComponent.class, HoldStateComponent.class)
            .map(h -> h.fraction).orElse(0f);
    }

    /**
     * The middle of the own hero's feet in window pixels; empty while there is none.
     */
    private Optional<Vector2> heroFeet(World world) {
        return world.firstWith(PlayerComponent.class, TransformComponent.class).map(transform -> {
            view.toScreen(transform.pos, feet);
            feet.add(Iso.SPRITE_CENTER, Iso.FEET);
            viewport.project(feet);
            return feet;
        });
    }

    @Override
    public void dispose() {
        shader.dispose();
    }
}
