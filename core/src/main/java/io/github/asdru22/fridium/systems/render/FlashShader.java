package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.utils.GdxRuntimeException;

/**
 * The sprite shader of {@link RenderSystem}, which can blend a sprite toward solid white for hit flashes.
 */
final class FlashShader {
    private FlashShader() {
    }

    /**
     * SpriteBatch's default shader, plus {@code u_flash}: 0 draws normally, 1 draws the sprite solid white.
     */
    static ShaderProgram create() {
        var vertex = """
            attribute vec4 %1$s;
            attribute vec4 %2$s;
            attribute vec2 %3$s0;
            uniform mat4 u_projTrans;
            varying vec4 v_color;
            varying vec2 v_texCoords;
            void main() {
            	v_color = %2$s;
            	v_color.a = v_color.a * (255.0 / 254.0);
            	v_texCoords = %3$s0;
            	gl_Position = u_projTrans * %1$s;
            }
            """.formatted(ShaderProgram.POSITION_ATTRIBUTE, ShaderProgram.COLOR_ATTRIBUTE,
            ShaderProgram.TEXCOORD_ATTRIBUTE);
        var fragment = """
            #ifdef GL_ES
            precision mediump float;
            #endif
            varying vec4 v_color;
            varying vec2 v_texCoords;
            uniform sampler2D u_texture;
            uniform float u_flash;
            void main() {
            	vec4 c = v_color * texture2D(u_texture, v_texCoords);
            	gl_FragColor = vec4(mix(c.rgb, vec3(1.0), u_flash), c.a);
            }
            """;
        var shader = new ShaderProgram(vertex, fragment);
        if (!shader.isCompiled()) throw new GdxRuntimeException("Flash shader: " + shader.getLog());
        return shader;
    }
}
