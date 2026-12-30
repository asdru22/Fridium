package io.github.asdru22.fridium.editor;

import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import java.util.Map;

/**
 * Marks tiles with one {@link MarkerKind}, replacing the marker there; a marker naming something (a mob its pool, a
 * door its map) names what is chosen for its kind's ref, and one of a kind that {@link MarkerKind#turns} is turned as
 * far as the {@link Target#turn}.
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
    public TextureRegion icon(EditorMap map, Map<MarkerKind.Ref, String> chosen) {
        return looks.of(kind, map, chosen.get(kind.ref), null);
    }

    @Override
    public boolean shows(EditorMap map, BlockPicker.Hit hit) {
        var marker = map.marker(hit.f(), hit.g());
        return Tool.onTop(map, hit) && marker != null && marker.kind() == kind;
    }

    @Override
    public boolean apply(EditorMap map, Target target) {
        if (!fits(map, target)) return false;
        var marker = new Marker(kind, target.f(), target.g(), target.chosen(kind.ref), target.turn());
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
        var facing = looks.facing(kind, target.turn());
        var inView = facing == null ? null : facing.turned(target.view());
        return new Ghost(looks.of(kind, map, target.chosen(kind.ref), inView), target.f(), target.g(),
            map.top(target.f(), target.g()), false, inView);
    }

    /**
     * Whether a marker can go on the target's tile: it has blocks and is not under a barrier, as what appears in one never
     * gets out, and something is chosen to name if its kind names anything.
     */
    private boolean fits(EditorMap map, Target target) {
        return !map.stack(target.f(), target.g()).isEmpty() && !map.walled(target.f(), target.g())
            && (kind.ref == MarkerKind.Ref.NONE || target.chosen(kind.ref) != null);
    }
}
