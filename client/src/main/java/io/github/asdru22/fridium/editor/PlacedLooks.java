package io.github.asdru22.fridium.editor;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import io.github.asdru22.fridium.components.physics.FacingComponent.Direction;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.Placed;
import io.github.asdru22.fridium.content.level.PlacedProp;

/**
 * How the creative mode draws what is placed on tiles: {@code markers} by their kind, {@code props} by their definition.
 */
record PlacedLooks(MarkerLooks markers, PropLooks props) {
    /**
     * The picture of {@code thing} on {@code map}, looking {@code inView} in the view: null if it looks the same from
     * everywhere.
     */
    TextureRegion of(Placed thing, EditorMap map, Direction inView) {
        return switch (thing) {
            case Marker marker -> markers.of(marker.kind(), map, marker.ref());
            case PlacedProp prop -> props.of(prop.prop(), prop.ref(), inView);
        };
    }
}
