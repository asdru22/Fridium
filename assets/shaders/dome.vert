// A dome's triangles, already placed in the frame buffer's game pixels by DomeRaster.
attribute vec2 a_position;
// Height of the triangle's middle, 0 at the floor to 1 at the peak: the same at its three corners, so it is flat.
attribute float a_height;
// Two of the corner's barycentric coordinates, the third is 1 minus both: (1, 0), (0, 1) or (0, 0).
attribute vec2 a_bary;
// Where the ground straight below the corner is in the texture of the land.
attribute vec2 a_ground;
uniform mat4 u_projTrans;
varying float v_height;
varying vec2 v_bary;
varying vec2 v_ground;

void main() {
	v_height = a_height;
	v_bary = a_bary;
	v_ground = a_ground;
	gl_Position = u_projTrans * vec4(a_position, 0.0, 1.0);
}
