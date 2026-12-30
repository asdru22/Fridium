package io.github.asdru22.fridium.editor;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import io.github.asdru22.fridium.content.level.Placed;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.props.PropDef;
import io.github.asdru22.fridium.strings.Txt;

/**
 * Places one kind of prop, turned as far as the {@link Target#turn} if it {@link PropDef.Placing#turns}.
 */
final class PropTool extends PlacedTool {
    private final PropDef prop;

    PropTool(PropDef prop, PlacedLooks looks) {
        super(looks, prop.placing().ref());
        this.prop = prop;
    }

    @Override
    public String name() {
        return prop.id();
    }

    @Override
    public Txt group() {
        return Txt.EDITOR_PROPS;
    }

    @Override
    protected Placed thing(Target target, String ref) {
        return new PlacedProp(prop, target.f(), target.g(), ref, target.turn());
    }

    @Override
    protected boolean puts(Placed thing) {
        return thing instanceof PlacedProp placed && placed.prop() == prop;
    }

    @Override
    protected TextureRegion icon(EditorMap map, String ref) {
        return looks.props().of(prop, ref, null);
    }
}
