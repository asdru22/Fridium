package io.github.asdru22.fridium.editor;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import io.github.asdru22.fridium.components.physics.FacingComponent.Direction;
import io.github.asdru22.fridium.content.props.DoorLook;
import io.github.asdru22.fridium.content.props.PropDef;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.looks.PropSprites;
import io.github.asdru22.fridium.server.route.Exit;

import java.util.Map;

/**
 * How the creative mode draws each prop a map places: as its {@link PropDef#look} says, still. A prop whose drawing in
 * play depends on more than what the map has it name, such as a door leaning on its wall, has a look of its own here.
 */
final class PropLooks {
    private final PropSprites sprites;
    private final Map<PropDef, Look> own;

    PropLooks(PropSprites sprites) {
        this.sprites = sprites;
        // A drawing for each side, as the game shows it; seen from behind, the side it would have from the front. The
        // look of the exit it names, open, else a wooden door.
        own = Map.of(Props.DOOR, (ref, inView) -> sprites.door(
            Exit.wayNamed(ref).map(way -> way.look).orElse(DoorLook.WOODEN).open(), inView == null || inView.right));
    }

    /**
     * The picture of a {@code prop} naming {@code ref} (as its {@link PropDef.Placing#ref} says, null if it names
     * nothing), looking {@code inView} in the view: null for the palette, and for props that look the same from
     * everywhere.
     */
    TextureRegion of(PropDef prop, String ref, Direction inView) {
        var look = own.get(prop);
        return look == null ? sprites.still(prop.look().of(ref)) : look.region(ref, inView);
    }

    private interface Look {
        TextureRegion region(String ref, Direction inView);
    }
}
