package io.github.asdru22.fridium.editor;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import io.github.asdru22.fridium.components.physics.FacingComponent.Direction;
import io.github.asdru22.fridium.content.level.Placed;
import io.github.asdru22.fridium.content.level.Ref;

import java.util.Map;

/**
 * Puts one kind of {@link Placed} thing on tiles, replacing what is placed there. One naming something, as a mob its
 * pool or a door its exit, names what is chosen for its {@link Ref}. They only go on tiles with blocks. Right click takes
 * what is placed off the tile clicked, whatever it is.
 */
abstract class PlacedTool implements Tool {
    protected final PlacedLooks looks;
    private final Ref ref;

    /**
     * Puts down things that name a {@code ref}.
     */
    PlacedTool(PlacedLooks looks, Ref ref) {
        this.looks = looks;
        this.ref = ref;
    }

    /**
     * One on the target's tile, naming {@code ref}, null for nothing.
     */
    protected abstract Placed thing(Target target, String ref);

    /**
     * Whether {@code thing} is of the kind this puts down.
     */
    protected abstract boolean puts(Placed thing);

    /**
     * Drawn in the palette, for one naming {@code ref}, null while nothing is chosen.
     */
    protected abstract TextureRegion icon(EditorMap map, String ref);

    /**
     * The way one put down at {@code target} looks in the unturned view; null for one that looks the same from
     * everywhere.
     */
    protected Direction facing(Target target) {
        return null;
    }

    @Override
    public final TextureRegion icon(EditorMap map, Map<Ref, String> chosen) {
        return icon(map, chosen.get(ref));
    }

    @Override
    public final boolean shows(EditorMap map, BlockPicker.Hit hit) {
        var there = map.thing(hit.f(), hit.g());
        return Tool.onTop(map, hit) && there != null && puts(there);
    }

    @Override
    public final boolean apply(EditorMap map, Target target) {
        if (!fits(map, target)) return false;
        var thing = thing(target, target.chosen(ref));
        return !thing.equals(map.thing(target.f(), target.g())) && map.put(thing);
    }

    @Override
    public final boolean erase(EditorMap map, Target target) {
        return map.take(target.hit().f(), target.hit().g()) || map.take(target.f(), target.g());
    }

    @Override
    public final Ghost ghost(EditorMap map, Target target) {
        if (!fits(map, target)) return null;
        var facing = facing(target);
        var inView = facing == null ? null : facing.turned(target.view());
        return new Ghost(looks.of(thing(target, target.chosen(ref)), map, inView), target.f(), target.g(),
            map.top(target.f(), target.g()), false, inView);
    }

    /**
     * Whether something can go on the target's tile: it has blocks and is not under a barrier, as what appears in one
     * never gets out, and something is chosen to name if this names anything.
     */
    private boolean fits(EditorMap map, Target target) {
        return !map.stack(target.f(), target.g()).isEmpty() && !map.walled(target.f(), target.g())
            && (ref == Ref.NONE || target.chosen(ref) != null);
    }
}
