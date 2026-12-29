package io.github.asdru22.fridium.editor;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import io.github.asdru22.fridium.content.decos.DecoDef;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.strings.Txt;

import java.util.Map;

/**
 * Puts one kind of decoration on top of the tile clicked, replacing the one there. Decorations only go on tiles with
 * blocks. Right click takes the decoration off the tile clicked, whatever its kind.
 */
final class DecoTool implements Tool {
    private final DecoDef deco;
    private final TextureRegion sprite;

    DecoTool(DecoDef deco, TextureRegion sprite) {
        this.deco = deco;
        this.sprite = sprite;
    }

    @Override
    public String name() {
        return deco.id().replace('_', ' ');
    }

    @Override
    public Txt group() {
        return Txt.EDITOR_DECO;
    }

    @Override
    public TextureRegion icon(EditorMap map, Map<MarkerKind.Ref, String> chosen) {
        return sprite;
    }

    @Override
    public boolean shows(EditorMap map, BlockPicker.Hit hit) {
        return Tool.onTop(map, hit) && map.deco(hit.f(), hit.g()) == deco;
    }

    @Override
    public boolean apply(EditorMap map, Target target) {
        return map.decorate(target.f(), target.g(), deco);
    }

    @Override
    public boolean erase(EditorMap map, Target target) {
        return map.undecorate(target.hit().f(), target.hit().g()) || map.undecorate(target.f(), target.g());
    }

    @Override
    public Ghost ghost(EditorMap map, Target target) {
        if (map.stack(target.f(), target.g()).isEmpty() || deco == map.deco(target.f(), target.g())) return null;
        return new Ghost(sprite, target.f(), target.g(), map.top(target.f(), target.g()), true);
    }
}
