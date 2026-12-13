package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.GdxRuntimeException;
import io.github.asdru22.fridium.entities.SpriteSheet;

/**
 * The sprite shader of {@link RenderSystem}, {@code shaders/sprite.vert} and {@code shaders/sprite.frag}: it can
 * blend a sprite toward solid white for hit flashes and draw a black outline around it. Its settings are uniforms,
 * so the batch is flushed only when one changes; sprites with the same settings still draw in one batch.
 */
final class SpriteShader implements Disposable {
    private final ShaderProgram program = new ShaderProgram(
        Gdx.files.internal("shaders/sprite.vert"), Gdx.files.internal("shaders/sprite.frag"));
    private final SpriteBatch batch;
    /**
     * The uniforms as last set; NaN and null until the first {@link #begin()} sets them.
     */
    private float flash = Float.NaN;
    private Texture outlined;

    SpriteShader(SpriteBatch batch) {
        if (!program.isCompiled()) throw new GdxRuntimeException("Sprite shader: " + program.getLog());
        this.batch = batch;
    }

    /**
     * Puts the shader on the batch and resets it to no flash and no outline. Call before {@code batch.begin()}.
     */
    void begin() {
        batch.setShader(program);
        program.bind();
        program.setUniformf("u_cell", SpriteSheet.CELL_W, SpriteSheet.CELL_H);
        program.setUniformf("u_flash", flash = 0);
        program.setUniformf("u_outline", 0);
        outlined = null;
    }

    /**
     * Takes the shader off the batch. Call after {@code batch.end()}.
     */
    void end() {
        batch.setShader(null);
    }

    /**
     * How far to blend what is drawn next toward white: 0 not at all, 1 solid white.
     */
    void flash(float value) {
        if (value == flash) return;
        batch.flush();
        flash = value;
        program.setUniformf("u_flash", flash);
    }

    /**
     * Outlines what is drawn next from {@code texture}, a sheet with {@link SpriteSheet} cells; null for no outline.
     */
    void outline(Texture texture) {
        if (texture == outlined) return;
        batch.flush();
        outlined = texture;
        program.setUniformf("u_outline", texture == null ? 0 : 1);
        if (texture != null) program.setUniformf("u_size", texture.getWidth(), texture.getHeight());
    }

    @Override
    public void dispose() {
        program.dispose();
    }
}
