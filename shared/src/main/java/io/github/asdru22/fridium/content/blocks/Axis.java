package io.github.asdru22.fridium.content.blocks;

import java.util.List;

/**
 * Variants of a block that lies one way or across it, such as a bridge. Which way is up to who puts it down: it leads
 * off the two {@link Edge edges} it is named by, whatever is around it.
 */
public final class Axis implements Variants {
    /**
     * The only instance: blocks that vary this way have the same names.
     */
    public static final Axis BOTH = new Axis();

    private static final String NS = "ns", WE = "we";

    private Axis() {
    }

    @Override
    public List<String> names() {
        return List.of(NS, WE);
    }

    @Override
    public String turned(String name) {
        return name.equals(NS) ? WE : NS;
    }

    @Override
    public int edges(String name) {
        return name.equals(NS) ? Edge.N.bit() | Edge.S.bit() : Edge.W.bit() | Edge.E.bit();
    }
}
