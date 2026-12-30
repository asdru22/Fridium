package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.physics.Ground;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LinePiecesTest {
    private static final Level LEVEL = Level.parse(
        "........",
        "........",
        "..####..",
        "........",
        "P.......");
    private static final float HEIGHT = 0.4f, H = Level.FLOOR_H + HEIGHT;
    private static final int WALL = 2;

    /**
     * A piece that only remembers what it was made of.
     */
    private record Piece(Vector3 from, Vector3 to, float start, float end, float depth) implements WorldDrawable {
        @Override
        public int layer() {
            return VisualComponent.ACTOR;
        }

        @Override
        public void draw(WorldPainter p) {
        }
    }

    private final IsoView view = new IsoView(0, 0);

    /**
     * What the line from {@code from} to {@code to} is drawn as.
     */
    private List<Piece> pieces(Vector3 from, Vector3 to) {
        var depths = new ActorDepth(LEVEL, view);
        var lines = new LinePieces(LEVEL);
        lines.add(from, to, HEIGHT, Piece::new, depths);
        depths.arrange();
        var queue = new ArrayList<WorldDrawable>();
        lines.queue(depths, queue);
        return queue.stream().map(Piece.class::cast).toList();
    }

    /**
     * Depth of the wall's lowest block over the floor right beside {@code piece}.
     */
    private float beside(Piece piece) {
        float f = piece.from().x + (piece.to().x - piece.from().x) * (piece.start() + piece.end()) / 2;
        return view.depth(new Vector3(Ground.tile(f), WALL, Level.FLOOR_H));
    }

    @Test
    void piecesJoinFromOneEndToTheOther() {
        var pieces = pieces(new Vector3(1, 0, H), new Vector3(5.2f, 0, H));
        assertEquals(9, pieces.size());
        assertEquals(0, pieces.getFirst().start());
        assertEquals(1, pieces.getLast().end());
        for (int i = 1; i < pieces.size(); i++) assertEquals(pieces.get(i - 1).end(), pieces.get(i).start());
    }

    /**
     * As between two arrows stuck in the side of one wall.
     */
    @Test
    void oneAlongAWallIsInFrontOfTheSideItIsOn() {
        for (float off : new float[]{0.05f, 0.2f, 0.4f}) {
            for (var piece : pieces(new Vector3(2, WALL - 0.5f - off, H), new Vector3(5, WALL - 0.5f - off, H)))
                assertTrue(piece.depth() > beside(piece), "in front, " + off + " off");
            for (var piece : pieces(new Vector3(2, WALL + 0.5f + off, H), new Vector3(5, WALL + 0.5f + off, H)))
                assertTrue(piece.depth() < beside(piece), "behind, " + off + " off");
        }
    }
}
