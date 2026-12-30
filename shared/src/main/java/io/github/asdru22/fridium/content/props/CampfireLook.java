package io.github.asdru22.fridium.content.props;

import io.github.asdru22.fridium.sprites.Sprites;

import java.util.List;

/**
 * A flickering fire, or its {@link Props#ASHES}.
 */
final class CampfireLook implements PropLook {
    private static final PropPicture FIRE = PropPicture.strip(Sprites.PROPS_CAMPFIRE, 16, 0.15f),
        BURNT_OUT = PropPicture.still(Sprites.PROPS_CAMPFIRE_ASHES);

    @Override
    public PropPicture of(String names) {
        return Props.ASHES.equals(names) ? BURNT_OUT : FIRE;
    }

    @Override
    public List<PropPicture> pictures() {
        return List.of(FIRE, BURNT_OUT);
    }
}
