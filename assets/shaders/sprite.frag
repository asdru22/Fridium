// SpriteBatch's default fragment shader, plus an outline around sprites and a white hit flash.
#ifdef GL_ES
precision mediump float;
#endif

varying vec4 v_color;
varying vec2 v_texCoords;
uniform sampler2D u_texture;
// 0 draws normally, 1 draws the sprite solid white.
uniform float u_flash;
// 1 outlines the sprite: every empty texel touching a filled one, sideways or diagonally, turns OUTLINE.
uniform float u_outline;
// Size of the texture, in texels.
uniform vec2 u_size;
// Size of a sprite sheet cell, in texels. Only texels in the same cell count as neighbours, so a sprite at a cell's
// edge does not outline itself against the next cell's sprite.
uniform vec2 u_cell;

const vec4 OUTLINE = vec4(0.0, 0.0, 0.0, 192.0 / 255.0);

// Alpha of the texel at offset from texel, or 0 outside cell.
float neighbour(vec2 texel, vec2 cell, vec2 offset) {
	vec2 t = texel + offset;
	if (floor(t / u_cell) != cell) return 0.0;
	return texture2D(u_texture, (t + 0.5) / u_size).a;
}

void main() {
	vec4 c = texture2D(u_texture, v_texCoords);
	if (u_outline > 0.5 && c.a == 0.0) {
		vec2 texel = floor(v_texCoords * u_size);
		vec2 cell = floor(texel / u_cell);
		float a = neighbour(texel, cell, vec2(1.0, 0.0));
		a = max(a, neighbour(texel, cell, vec2(-1.0, 0.0)));
		a = max(a, neighbour(texel, cell, vec2(0.0, 1.0)));
		a = max(a, neighbour(texel, cell, vec2(0.0, -1.0)));
		a = max(a, neighbour(texel, cell, vec2(1.0, 1.0)));
		a = max(a, neighbour(texel, cell, vec2(1.0, -1.0)));
		a = max(a, neighbour(texel, cell, vec2(-1.0, 1.0)));
		a = max(a, neighbour(texel, cell, vec2(-1.0, -1.0)));
		if (a > 0.0) c = OUTLINE;
	}
	c *= v_color;
	gl_FragColor = vec4(mix(c.rgb, vec3(1.0), u_flash), c.a);
}
