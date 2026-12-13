package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.ecs.Component;

/**
 * On a damaged entity: its newest {@link DamagePopupComponent}, which later hits add to while it is still merging.
 */
public final class DamagePopupLinkComponent implements Component {
    public DamagePopupComponent popup;
}
