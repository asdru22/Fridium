package io.github.asdru22.fridium.systems.render.shader;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.GdxRuntimeException;
import io.github.asdru22.fridium.components.render.DomeIndicatorComponent;

/**
 * Rasterizes a dome's triangles with {@code shaders/dome.vert} and {@code shaders/dome.frag}: each flat, coloured by
 * its height, with a dark line along its edges, and nothing where the map has no ground below. Corners come in as {@link #FLOATS} floats each, placed in game pixels
 * by {@link io.github.asdru22.fridium.systems.render.world.DomeRaster}; this only turns them into pixels of the bound
 * frame buffer.
 */
public final class DomeShader implements Disposable {
    /**
     * Floats per corner: x, y in game pixels, the triangle's height from 0 to 1, two barycentric coordinates,
     * the place in the {@link LandMask} of the ground below.
     */
    public static final int FLOATS = 7;

    private final ShaderProgram program = new ShaderProgram(
        Gdx.files.internal("shaders/dome.vert"), Gdx.files.internal("shaders/dome.frag"));
    private final Mesh mesh = new Mesh(false, DomeMesh.TRIANGLES * 3, 0,
        new VertexAttribute(Usage.Position, 2, "a_position"),
        new VertexAttribute(Usage.Generic, 1, "a_height"),
        new VertexAttribute(Usage.Generic, 2, "a_bary"),
        new VertexAttribute(Usage.Generic, 2, "a_ground"));
    private final Matrix4 projection = new Matrix4();

    public DomeShader() {
        if (!program.isCompiled()) throw new GdxRuntimeException("Dome shader: " + program.getLog());
    }

    /**
     * Draws {@code count} corners of {@code corners} into the bound frame buffer, {@code width} by {@code height} game
     * pixels, in {@code dome}'s colours, only over {@code land}, shaded by {@code shade} and faded by {@code fade} (1 for neither). Blending is
     * off: triangles of one half never overlap, and the buffer keeps their alpha for the batch to blend.
     */
    public void draw(float[] corners, int count, int width, int height, DomeIndicatorComponent dome, LandMask land,
              float shade, float fade) {
        if (count == 0) return;
        mesh.setVertices(corners, 0, count * FLOATS);
        Gdx.gl.glDisable(GL20.GL_BLEND);
        program.bind();
        program.setUniformMatrix("u_projTrans", projection.setToOrtho2D(0, 0, width, height));
        land.bind();
        program.setUniformi("u_land", 0);
        color("u_bottom", dome.bottom);
        color("u_middle", dome.middle);
        color("u_top", dome.top);
        color("u_edge", dome.edge);
        program.setUniformf("u_shade", shade);
        program.setUniformf("u_fade", fade);
        mesh.render(program, GL20.GL_TRIANGLES, 0, count);
    }

    private void color(String uniform, Color c) {
        program.setUniformf(uniform, c.r, c.g, c.b, c.a);
    }

    @Override
    public void dispose() {
        program.dispose();
        mesh.dispose();
    }
}
