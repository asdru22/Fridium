package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * A damage or heal number, on its own entity, above {@code target}. Hits on the same target within {@link #MERGE_WINDOW} of
 * the previous one add to it: the number rolls from the old total to the new one and pops. Once a crit lands it
 * turns orange with a "!". It starts above the target's head and quickly lifts a little; when the window closes it stops following the target, rises and fades out.
 * {@link io.github.asdru22.fridium.systems.render.DamagePopupSystem} updates and draws it.
 */
public final class DamagePopupComponent implements Component {
    public static final float MERGE_WINDOW = 0.55f;
    private static final String DODGE_TEXT = "DODGE!";
    private static final float ROLL_TIME = 0.2f;
    private static final float PUNCH_TIME = 0.15f;
    private static final float FADE_TIME = 0.5f;
    private static final float EMERGE_TIME = 0.18f;
    private static final float PUNCH = 0.45f;
    private static final float CRIT_SCALE = 1.2f;

    public final Entity target;
    /**
     * Counts health given back, shown with a "+", instead of damage.
     */
    public final boolean healing;
    /**
     * Where the target stands, in world space; frozen once the popup stops merging.
     */
    public final Vector3 anchor = new Vector3();

    private double from;
    private double total;
    private double shown;
    private boolean crit;
    /**
     * A dodge shows as text and wins over numbers merged into the same popup.
     */
    private boolean dodged;
    private float sinceHit;
    private float age;
    private float rollTime = ROLL_TIME;
    private float punchTime = PUNCH_TIME;

    public DamagePopupComponent(Entity target, boolean healing) {
        this.target = target;
        this.healing = healing;
        follow();
    }

    public void add(Hit hit) {
        if (hit.dodged()) dodged = true;
        crit |= hit.crit();
        count(hit.amount());
    }

    public void heal(double amount) {
        count(amount);
    }

    private void count(double amount) {
        from = total == 0 ? amount : shown; // the first one shows at once, later ones roll up
        total += amount;
        sinceHit = 0;
        rollTime = 0;
        punchTime = 0;
    }

    public void update(float delta) {
        if (merging()) follow();
        sinceHit += delta;
        age += delta;
        rollTime = Math.min(rollTime + delta, ROLL_TIME);
        punchTime = Math.min(punchTime + delta, PUNCH_TIME);
        float p = 1 - rollTime / ROLL_TIME;
        shown = total - (total - from) * p * p * p; // ease-out cubic
    }

    private void follow() {
        target.getComponent(TransformComponent.class).ifPresent(t -> anchor.set(t.pos));
    }

    /**
     * Whether the next hit on the target adds to this popup instead of starting a new one.
     */
    public boolean merging() {
        return sinceHit < MERGE_WINDOW;
    }

    public boolean finished() {
        return sinceHit >= MERGE_WINDOW + FADE_TIME;
    }

    /**
     * From 0 to 1, easing out, over the popup's first moments: lifts it as it appears.
     */
    public float emerge() {
        float p = 1 - Math.min(age / EMERGE_TIME, 1);
        return 1 - p * p * p;
    }

    /**
     * 0 while merging, then from 0 to 1 while fading out. Drives the rise.
     */
    public float fade() {
        return Math.clamp((sinceHit - MERGE_WINDOW) / FADE_TIME, 0f, 1f);
    }

    public float alpha() {
        float f = fade();
        return 1 - f * f;
    }

    public float scale() {
        float p = 1 - punchTime / PUNCH_TIME;
        return (crit ? CRIT_SCALE : 1) * (1 + PUNCH * p * p);
    }

    public boolean crit() {
        return crit;
    }

    public boolean dodged() {
        return dodged;
    }

    public String text() {
        if (dodged) return DODGE_TEXT;
        if (healing) return "+" + Math.max(1, Math.round(shown)); // a sliver of health never reads "+0"
        return Math.round(shown) + (crit ? "!" : "");
    }
}
