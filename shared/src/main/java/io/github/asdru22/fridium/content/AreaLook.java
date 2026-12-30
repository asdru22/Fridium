package io.github.asdru22.fridium.content;

import io.github.asdru22.fridium.components.ability.AreaComponent;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * How a circle on the floor looks: an area effect's reach, such as a totem's ring, a rain of arrows or a taunt.
 * Server side data, sent to clients with the circle's radius
 * ({@link io.github.asdru22.fridium.net.Protocol.EntityState#areaOutline}, {@code areaFill}, {@code areaPulse}).
 * Colours are RGBA8888 ({@code 0xRRGGBBAA}), as libGDX's {@code Color.rgba8888}: content may not use drawing classes.
 *
 * @param outline colour of the 1-pixel edge of the circle
 * @param fill    colour of the inside; alpha 0 for the outline alone
 * @param pulse   true to throb in opacity, to draw the eye; false to stay steady
 */
public record AreaLook(int outline, int fill, boolean pulse) implements AreaShape {
    /**
     * Red, filled: where foes get hurt or provoked.
     */
    public static final AreaLook DANGER = new AreaLook(0xF22626FF, 0xF2262638, true);
    /**
     * Red outline: how far something reaches for its targets, without hurting the whole area.
     */
    public static final AreaLook REACH = new AreaLook(0xF22626FF, 0xF2262600, true);
    /**
     * Green, filled: where allies get healed.
     */
    public static final AreaLook HEALING = new AreaLook(0x59E673FF, 0x59E67338, true);
    /**
     * Yellow, filled: the glow of a campfire that still heals.
     */
    public static final AreaLook WARMTH = new AreaLook(0xFFC04DFF, 0xFFC04D48, true);
    /**
     * Pale blue, filled: where time passes slower for foes.
     */
    public static final AreaLook SLOW = new AreaLook(0x8FB8FFFF, 0x8FB8FF38, true);

    /**
     * Brown, filled, steady: ground full of thorns that hurts foes on it.
     */
    public static final AreaLook THORNS = new AreaLook(0xB8763DFF, 0xB8763D48, false);
    /**
     * Yellow, filled, steady: a trap waiting for a foe, or where one just sprang.
     */
    public static final AreaLook TRAP = new AreaLook(0xFFE34DFF, 0xFFE34D48, false);
    /**
     * Orange, filled strongly: where a keg of powder blew up.
     */
    public static final AreaLook BLAST = new AreaLook(0xFFE08AFF, 0xFF8A1F90, false);
    /**
     * Dark orange, filled: ground that burns foes on it.
     */
    public static final AreaLook BURNING = new AreaLook(0xE0521FFF, 0xE0521F48, true);

    /**
     * Steel grey, filled: where arrows burst.
     */
    public static final AreaLook SHRAPNEL = new AreaLook(0xD8DCE6FF, 0xD8DCE660, false);

    @Override
    public void mark(Entity e, float radius) {
        e.addComponent(AreaComponent.class, new AreaComponent(radius, this));
    }
}
