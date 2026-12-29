package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * A damage or heal number, on its own entity, above {@code target}. Hits on the same target while {@link #clock} merges
 * add to it: {@link #number} rolls from the old total to the new one and pops. Once a crit lands it grows and its
 * {@link PopupStyle} marks it. It follows the target until merging ends, then rises and fades out.
 * {@link io.github.asdru22.fridium.systems.render.hud.DamagePopupSystem} updates and draws it.
 */
public final class DamagePopupComponent implements Component {
    private static final float POP = 0.45f;
    private static final float CRIT_SCALE = 1.2f;

    public final Entity target;
    /**
     * Where the target stands, in world space; frozen once the popup stops merging.
     */
    public final Vector3 anchor = new Vector3();
    public final RollingNumber number = new RollingNumber();
    public final PopupClock clock = new PopupClock();

    private PopupStyle style;
    private boolean crit;

    public DamagePopupComponent(Entity target, PopupStyle style) {
        this.target = target;
        this.style = style;
        follow();
    }

    public void add(Hit hit) {
        style = style.after(hit);
        crit |= hit.crit();
        count(hit.amount());
    }

    public void heal(double amount) {
        count(amount);
    }

    private void count(double amount) {
        number.add(amount);
        clock.hit();
    }

    public void update(float delta) {
        if (clock.merging()) follow();
        clock.update(delta);
        number.update(delta);
    }

    private void follow() {
        target.getComponent(TransformComponent.class).ifPresent(t -> anchor.set(t.pos));
    }

    public float scale() {
        return (crit ? CRIT_SCALE : 1) * (1 + POP * number.pop());
    }

    public String text() {
        return style.text(number.shown(), crit);
    }

    public Color fill(boolean onPlayer) {
        return style.fill(crit, onPlayer);
    }
}
