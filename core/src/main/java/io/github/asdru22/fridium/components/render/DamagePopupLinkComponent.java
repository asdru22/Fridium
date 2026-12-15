package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.ecs.Component;

/**
 * On a damaged or healed entity: its newest {@link DamagePopupComponent} of each sort, which later hits or heals add
 * to while it is still merging.
 */
public final class DamagePopupLinkComponent implements Component {
    public DamagePopupComponent popup;
    public DamagePopupComponent healPopup;
}
