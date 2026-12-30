package io.github.asdru22.fridium.content.blocks;

import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Variants of a block with something leading off some of its tile's edges, such as a path: one for each set of at least
 * one {@link Edge}, named by their letters. In creative mode it leads to whatever there is to join around it.
 */
public final class Edges implements Variants {
    /**
     * The only instance: blocks that vary this way have the same names.
     */
    public static final Edges ALL = new Edges();

    /**
     * Each set's name by its number, the empty one's null. Their letters are in the order the sprites have them.
     */
    private static final String[] NAMES = {null, "n", "e", "ne", "s", "ns", "se", "nes",
        "w", "nw", "we", "new", "sw", "nsw", "esw", "nesw"};
    private static final int NS = Edge.N.bit() | Edge.S.bit(), WE = Edge.W.bit() | Edge.E.bit();
    private static final String CROSS = "nesw", CROSS_SPRITE = "cross";

    private Edges() {
    }

    /**
     * The variant leading off {@code edges}, at least one.
     */
    public static String name(int edges) {
        if (edges <= 0 || edges >= NAMES.length) throw new IllegalArgumentException("No variant for edges " + edges);
        return NAMES[edges];
    }

    /**
     * Straight first.
     */
    @Override
    public List<String> names() {
        return IntStream.concat(IntStream.of(NS), IntStream.range(1, NAMES.length).filter(edges -> edges != NS))
            .mapToObj(Edges::name).toList();
    }

    @Override
    public String turned(String name) {
        return name(Edge.turned(edges(name)));
    }

    @Override
    public int edges(String name) {
        return Arrays.asList(NAMES).indexOf(name);
    }

    @Override
    public boolean joins() {
        return true;
    }

    /**
     * With nothing to join it lies straight, along the way it led before.
     */
    @Override
    public String fitting(String name, int edges) {
        if (edges != 0) return name(edges);
        return name((edges(name) & NS) != 0 ? NS : WE);
    }

    @Override
    public String sprite(String name) {
        return name.equals(CROSS) ? CROSS_SPRITE : name;
    }
}
