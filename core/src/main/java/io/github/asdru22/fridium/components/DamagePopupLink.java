package io.github.asdru22.fridium.components;

import io.github.asdru22.fridium.ecs.Component;

/** On a damaged entity: its newest {@link DamagePopup}, which later hits add to while it is still merging. */
public final class DamagePopupLink implements Component {
	public DamagePopup popup;
}
