package io.github.asdru22.fridium.editor;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.Placed;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;

/**
 * Marks tiles with one {@link MarkerKind}.
 */
final class MarkerTool extends PlacedTool {
    private final MarkerKind kind;

    MarkerTool(MarkerKind kind, PlacedLooks looks) {
        super(looks, kind.ref);
        this.kind = kind;
    }

    @Override
    public String name() {
        return Text.get(Txt.EDITOR_SPAWN, kind.id);
    }

    @Override
    public Txt group() {
        return Txt.EDITOR_MARKERS;
    }

    @Override
    protected Placed thing(Target target, String ref) {
        return new Marker(kind, target.f(), target.g(), ref);
    }

    @Override
    protected boolean puts(Placed thing) {
        return thing instanceof Marker marker && marker.kind() == kind;
    }

    @Override
    protected TextureRegion icon(EditorMap map, String ref) {
        return looks.markers().of(kind, map, ref);
    }
}
