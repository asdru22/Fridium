package io.github.asdru22.fridium.components.progression;

import io.github.asdru22.fridium.content.progression.XpDrop;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side, on a mob: the XP it gives when it dies, split evenly among the players who hit it.
 */
public final class XpDropComponent implements Component {
    public final XpDrop drop;
    /**
     * Set once the XP is given, so a body that lies dying for several ticks gives it once.
     */
    public boolean given;

    public XpDropComponent(XpDrop drop) {
        this.drop = drop;
    }
}
