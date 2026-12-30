package io.github.asdru22.fridium.content.blocks;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;

class BlockStateTest {
    @Test
    void directionalBlocksComeBackAfterAFullTurn() {
        for (var state : Blocks.states()) {
            assertSame(state, state.turned(4), state.id());
            assertSame(state, state.turned(1).turned(1).turned(1).turned(1), state.id());
            assertSame(state, state.turned(1).turned(-1), state.id());
            assertSame(state.block(), state.turned(1).block(), state.id());
        }
        assertSame(Blocks.GRASS.state(), Blocks.GRASS.state().turned(1));
        assertSame(Blocks.BRIDGE.state("we"), Blocks.BRIDGE.state("ns").turned(1));
        assertSame(path("nw"), path("ne").turned(1));
        assertSame(path("esw"), path("nsw").turned(1));
        assertSame(path("nesw"), path("nesw").turned(1));
        assertSame(path("se"), path("ne").turned(-1));
    }

    /**
     * What a turned one leads off by is drawn where the view shows those edges.
     */
    @Test
    void everyVariantIsNamedByTheEdgesItLeadsOff() {
        assertEquals(15, Blocks.GRASS_PATH.states().size());
        assertEquals(2, Blocks.BRIDGE.states().size());
        for (var variants : new Variants[]{Edges.ALL, Axis.BOTH}) {
            for (var name : variants.names()) {
                int edges = variants.edges(name);
                assertEquals(name.length(), Integer.bitCount(edges), name);
                for (var edge : Edge.values())
                    assertEquals(name.contains(edge.name().toLowerCase()), edge.in(edges), name);
                assertEquals(Edge.turned(edges), variants.edges(variants.turned(name)), name);
            }
        }
    }

    /**
     * Sprites of variants are found by name, so no constant fails to compile when one is missing.
     */
    @Test
    void everyStateHasASpriteOfItsOwn() {
        for (var block : Blocks.all()) {
            var sprites = new HashSet<String>();
            for (var state : block.states()) {
                var name = state.sprite().name();
                assertTrue(Files.exists(Path.of("../sprites", name + ".png")), state.id() + " has no " + name);
                assertTrue(sprites.add(name), "two of " + block.id() + " look like " + name);
            }
        }
    }

    @Test
    void everyStateIsFoundByItsId() {
        for (var state : Blocks.states()) assertSame(state, Blocks.state(state.id()));
        assertEquals("grass", Blocks.GRASS.state().id());
        assertEquals("grass_path[ne]", path("ne").id());
        assertEquals("bridge[ns]", Blocks.BRIDGE.state("ns").id());
        for (var bad : new String[]{"grass_path", "grass_path[]", "grass_path[en]", "grass_path[ne", "grass[ne]", "lava", "[ne]"})
            assertThrows(IllegalArgumentException.class, () -> Blocks.state(bad), bad);
    }

    @Test
    void pathsFitWhatIsAroundThemAndBridgesDoNot() {
        assertSame(path("nsw"), path("e").fitting(Edge.N.bit() | Edge.S.bit() | Edge.W.bit()));
        assertSame(path("ns"), path("s").fitting(0));
        assertSame(path("we"), path("w").fitting(0));
        var bridge = Blocks.BRIDGE.state("ns");
        assertSame(bridge, bridge.fitting(Edge.E.bit()));
        assertSame(Blocks.GRASS.state(), Blocks.GRASS.state().fitting(Edge.E.bit()));
        for (var edge : Edge.values()) {
            assertTrue(path("ns").meets(edge), "a path would turn to it");
            assertEquals(edge == Edge.N || edge == Edge.S, bridge.meets(edge));
            assertFalse(Blocks.GRASS.state().meets(edge));
            assertSame(edge, edge.opposite().opposite());
            assertEquals(-edge.df, edge.opposite().df);
            assertEquals(-edge.dg, edge.opposite().dg);
        }
    }

    private static BlockState path(String edges) {
        return Blocks.GRASS_PATH.state(edges);
    }
}
