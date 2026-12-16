package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.combat.AttackMirror;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.function.BooleanSupplier;

/**
 * Client side: draws the hero's cursor sprite centred on the mouse, outlined like the world's sprites, and under it,
 * while the attack cools down, a bar that fills until the {@link AttackMirror} is ready. The screen hides the system
 * cursor. Over a thing in reach, the grab cursor takes the hero's place. Sizes are in game pixels, drawn as whole screen pixels like the HUD. Add it last, so it is on top of the
 * windows too.
 */
public final class CursorSystem implements GameSystem, Disposable {
    /**
     * Inner size of the cooldown bar, in game pixels; the outline adds 1 on each side.
     */
    private static final int BAR_WIDTH = 9, BAR_HEIGHT = 1;
    private static final Color EMPTY = new Color(0.2f, 0.2f, 0.25f, 1f);

    private final PixelKit kit;
    private final Viewport viewport;
    private final AtlasRegion aim, grab;
    /**
     * Whether a click now takes or opens what is under the mouse.
     */
    private final BooleanSupplier grabbing;
    private final AttackMirror attack;
    private final SpriteShader shader;

    public CursorSystem(PixelKit kit, Viewport viewport, AtlasRegion aim, AtlasRegion grab, BooleanSupplier grabbing,
                        AttackMirror attack) {
        this.kit = kit;
        this.viewport = viewport;
        this.aim = aim;
        this.grab = grab;
        this.grabbing = grabbing;
        this.attack = attack;
        this.shader = new SpriteShader(kit.batch());
    }

    @Override
    public void update(World world, float delta) {
        int size = Math.max(1, Math.round(Iso.scale(viewport)));
        var cursor = grabbing.getAsBoolean() ? grab : aim;
        // Bottom-left corner of the sprite's full frame, the mouse on its middle pixel.
        int x = Gdx.input.getX() - cursor.originalWidth / 2 * size;
        int y = Gdx.graphics.getHeight() - Gdx.input.getY() - cursor.originalHeight / 2 * size;
        var batch = kit.batch();

        shader.begin();
        kit.beginScreen();
        shader.outline(cursor.getTexture());
        // The packer trims empty pixels: the offsets put what is left back in its place within the frame.
        batch.draw(cursor, x + cursor.offsetX * size, y + cursor.offsetY * size,
            cursor.getRegionWidth() * size, cursor.getRegionHeight() * size);
        batch.end();
        shader.end();

        float readiness = attack.readiness();
        if (readiness < 1) {
            kit.beginScreen();
            kit.bar(x + (cursor.originalWidth - BAR_WIDTH) / 2 * size, y - (BAR_HEIGHT + 1) * size,
                BAR_WIDTH * size, BAR_HEIGHT * size, size, size, readiness, 0, EMPTY, Color.WHITE, 1);
            batch.end();
        }
        batch.setColor(Color.WHITE);
    }

    @Override
    public void dispose() {
        shader.dispose();
    }
}
