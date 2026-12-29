package io.github.asdru22.fridium.systems.render.shader;

import com.badlogic.gdx.math.Vector3;

import java.util.ArrayList;
import java.util.List;

/**
 * The triangles of a geodesic half sphere of radius 1 standing on the floor at the origin, z up: an icosahedron with a
 * corner on top, split {@link #SPLITS} times, each new corner pushed out onto the sphere, keeping the upper half. The
 * icosahedron's equator corners come out of the first split exactly at z = 0, so the bottom edge lies flat on the
 * floor. Each triangle winds counterclockwise seen from outside, so its side facing the camera can be told by its
 * winding on screen. Built once, shared by every dome.
 */
public final class DomeMesh {
    /**
     * Times each triangle is split into four: 2 gives 160 triangles, small enough to stay readable as facets.
     */
    private static final int SPLITS = 2;
    /**
     * x, y, z of each corner, three corners per triangle.
     */
    public static final float[] CORNERS = build();
    public static final int TRIANGLES = CORNERS.length / 9;

    private DomeMesh() {
    }

    private static float[] build() {
        var faces = icosahedron();
        for (int i = 0; i < SPLITS; i++) faces = split(faces);
        var kept = new ArrayList<Vector3[]>();
        for (var t : faces) {
            // Every triangle lies wholly on one side of the equator; its middle says which.
            if (t[0].z + t[1].z + t[2].z > 1e-4f) kept.add(t);
        }
        var out = new float[kept.size() * 9];
        int i = 0;
        for (var t : kept) {
            for (var c : outward(t)) {
                out[i++] = c.x;
                out[i++] = c.y;
                out[i++] = c.z;
            }
        }
        return out;
    }

    /**
     * The icosahedron with corners on the unit sphere: one at each pole and two rings of five at z = ±1/√5, the lower
     * ring turned half a step from the upper.
     */
    private static List<Vector3[]> icosahedron() {
        float ringZ = (float) (1 / Math.sqrt(5)), ringR = 2 * ringZ;
        var north = new Vector3(0, 0, 1);
        var south = new Vector3(0, 0, -1);
        var upper = new Vector3[5];
        var lower = new Vector3[5];
        for (int k = 0; k < 5; k++) {
            double a = Math.toRadians(72 * k), b = Math.toRadians(72 * k + 36);
            upper[k] = new Vector3((float) Math.cos(a) * ringR, (float) Math.sin(a) * ringR, ringZ);
            lower[k] = new Vector3((float) Math.cos(b) * ringR, (float) Math.sin(b) * ringR, -ringZ);
        }
        var faces = new ArrayList<Vector3[]>();
        for (int k = 0; k < 5; k++) {
            int n = (k + 1) % 5;
            faces.add(new Vector3[]{north, upper[k], upper[n]});
            faces.add(new Vector3[]{upper[k], lower[k], upper[n]});
            faces.add(new Vector3[]{upper[n], lower[k], lower[n]});
            faces.add(new Vector3[]{south, lower[n], lower[k]});
        }
        return faces;
    }

    /**
     * Each triangle as four, its edges' middles pushed out onto the sphere.
     */
    private static List<Vector3[]> split(List<Vector3[]> faces) {
        var out = new ArrayList<Vector3[]>(faces.size() * 4);
        for (var t : faces) {
            var ab = middle(t[0], t[1]);
            var bc = middle(t[1], t[2]);
            var ca = middle(t[2], t[0]);
            out.add(new Vector3[]{t[0], ab, ca});
            out.add(new Vector3[]{t[1], bc, ab});
            out.add(new Vector3[]{t[2], ca, bc});
            out.add(new Vector3[]{ab, bc, ca});
        }
        return out;
    }

    private static Vector3 middle(Vector3 a, Vector3 b) {
        return new Vector3(a).add(b).nor();
    }

    /**
     * {@code t} wound counterclockwise seen from outside: its normal points away from the sphere's middle.
     */
    private static Vector3[] outward(Vector3[] t) {
        var normal = new Vector3(t[1]).sub(t[0]).crs(new Vector3(t[2]).sub(t[0]));
        var center = new Vector3(t[0]).add(t[1]).add(t[2]);
        return normal.dot(center) >= 0 ? t : new Vector3[]{t[0], t[2], t[1]};
    }
}
