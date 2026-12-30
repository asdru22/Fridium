package io.github.asdru22.fridium.content.props;

import io.github.asdru22.fridium.components.physics.FacingComponent.Direction;
import io.github.asdru22.fridium.sprites.SpriteRef;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;
import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.*;

class PropsTest {
    @Test
    void everyPropHasItsSprites() throws IOException {
        for (var prop : Props.all()) {
            assertFalse(prop.look().pictures().isEmpty(), prop.id());
            for (var picture : prop.look().pictures()) {
                var drawn = drawn(picture.sprite());
                if (picture.frameWidth() == 0) continue;
                assertEquals(0, ImageIO.read(drawn).getWidth() % picture.frameWidth(), prop.id() + " frames");
                assertTrue(picture.frameTime() > 0, prop.id());
            }
            if (prop.hold() != null) drawn(prop.hold().cursor());
        }
        for (var look : DoorLook.ALL)
            for (var sides : new DoorLook.Sides[]{look.open(), look.shut()}) {
                drawn(sides.right());
                drawn(sides.left());
            }
    }

    private static File drawn(SpriteRef sprite) {
        var file = new File("../sprites/" + sprite.name() + ".png");
        assertTrue(file.isFile(), "nobody drew " + file);
        return file;
    }

    @Test
    void anUnturnedDoorLooksAsItsSpriteIsDrawn() {
        assertEquals(Direction.DOWN_RIGHT, Props.DOOR.facing(0));
    }

    @Test
    void fourTurnsOfADoorLookEveryWayAndComeBack() {
        var seen = EnumSet.noneOf(Direction.class);
        for (int turn = 0; turn < 4; turn++) seen.add(Props.DOOR.facing(turn));
        assertEquals(EnumSet.allOf(Direction.class), seen);
        assertEquals(Props.DOOR.facing(1), Props.DOOR.facing(5));
        assertEquals(Props.DOOR.facing(3), Props.DOOR.facing(-1));
    }

    @Test
    void whatDoesNotTurnLooksTheSameFromEverywhere() {
        assertNull(Props.CHEST.facing(1));
        assertNull(Props.GRAVE.facing(1));
    }
}
