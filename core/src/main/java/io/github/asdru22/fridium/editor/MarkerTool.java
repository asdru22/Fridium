package io.github.asdru22.fridium.editor;

import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import io.github.asdru22.fridium.level.Marker;
import io.github.asdru22.fridium.level.MarkerKind;

/**
 * Marks tiles with one {@link MarkerKind}, replacing the marker there; a mob marker names the chosen spawn pool, a
 * door the chosen map.
 * Markers only go on tiles with blocks. Right click takes the marker off the tile clicked, whatever its kind.
 */
final class MarkerTool implements Tool {
    private final MarkerKind kind;
    private final MarkerLooks looks;

    MarkerTool(MarkerKind kind, MarkerLooks looks) {
        this.kind = kind;
        this.looks = looks;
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
    public TextureRegion icon(EditorMap map, String pool) {
        return looks.of(kind, map, pool);
    }

    @Override
    public boolean shows(EditorMap map, BlockPicker.Hit hit) {
        var marker = map.marker(hit.f(), hit.g());
        return Tool.onTop(map, hit) && marker != null && marker.kind() == kind;
    }

    @Override
    public boolean apply(EditorMap map, Target target) {
        if (!fits(map, target)) return false;
        var marker = new Marker(kind, target.f(), target.g(), kind.pooled ? target.pool() : null,
            kind.leads ? target.to() : null);
        if (marker.equals(map.marker(target.f(), target.g()))) return false;
        return map.mark(marker);
    }

    @Override
    public boolean erase(EditorMap map, Target target) {
        return map.unmark(target.hit().f(), target.hit().g()) || map.unmark(target.f(), target.g());
    }

    @Override
    public Ghost ghost(EditorMap map, Target target) {
        if (!fits(map, target)) return null;
        return new Ghost(looks.of(kind, map, target.pool()), target.f(), target.g(), map.top(target.f(), target.g()), false);
    }

    /**
     * Whether a marker can go on the target's tile: it has blocks, and there is a pool or a map to name if needed.
     */
    private boolean fits(EditorMap map, Target target) {
        return !map.stack(target.f(), target.g()).isEmpty() && (!kind.pooled || target.pool() != null)
            && (!kind.leads || target.to() != null);
    }
}
