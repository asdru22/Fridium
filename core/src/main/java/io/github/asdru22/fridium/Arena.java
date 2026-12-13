package io.github.asdru22.fridium;

/** The play area both the server and its clients build: a flat square floor of grass tiles. */
public final class Arena {
	/** Side of the floor, in tiles. */
	public static final int FLOOR_SIZE = 16;
	/** The middle of the floor on both the f and g axes, in tiles. */
	public static final float CENTER = FLOOR_SIZE / 2f;

	private Arena() {
	}
}
