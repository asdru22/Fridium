// A dome's triangles: a colour from bottom through middle to top by height, and a line of edge colour along each edge,
// about one pixel wide between two triangles. Drawn without blending: the frame buffer keeps the colours as they are,
// alpha included, and the batch blends the whole half later.
#ifdef GL_ES
#extension GL_OES_standard_derivatives : enable
precision mediump float;
#endif

varying float v_height;
varying vec2 v_bary;
varying vec2 v_ground;
// Opaque where the map has ground, clear past its end: the dome is cut off there.
uniform sampler2D u_land;
uniform vec4 u_bottom;
uniform vec4 u_middle;
uniform vec4 u_top;
uniform vec4 u_edge;
// Brightness and opacity of this half: below 1 darkens and thins the inside of the far half, seen through the near one.
uniform float u_shade;
uniform float u_fade;

void main() {
	vec4 c = v_height < 0.5
		? mix(u_bottom, u_middle, v_height * 2.0)
		: mix(u_middle, u_top, v_height * 2.0 - 1.0);
	vec3 b = vec3(v_bary, 1.0 - v_bary.x - v_bary.y);
	// Half a pixel from each side of an edge: the triangles on both sides make one line together.
	vec3 near = step(b, fwidth(b) * 0.5);
	if (max(near.x, max(near.y, near.z)) > 0.0) c = u_edge;
	if (texture2D(u_land, v_ground).a < 0.5) discard;
	gl_FragColor = vec4(c.rgb * u_shade, c.a * u_fade);
}
