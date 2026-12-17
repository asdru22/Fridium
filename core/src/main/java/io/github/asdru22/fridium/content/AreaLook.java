package io.github.asdru22.fridium.content;

/**
 * How a circle on the floor looks: an area effect's reach, such as a totem's ring, a rain of arrows or a taunt.
 * Server side data, sent to clients with the circle's radius
 * ({@link io.github.asdru22.fridium.net.Protocol.EntityState#areaColor}, {@code areaFill}, {@code areaPulse}).
 *
 * @param rgba colour as RGBA8888 ({@code 0xRRGGBBAA}), as libGDX's {@code Color.rgba8888}: content may not use
 *             drawing classes
 * @param fill  true for a solid outline around a faint fill, false for the outline alone
 * @param pulse true to throb in opacity, to draw the eye; false to stay steady
 */
public record AreaLook(int rgba, boolean fill, boolean pulse) {
    /**
     * Red, filled: where foes get hurt or provoked.
     */
    public static final AreaLook DANGER = new AreaLook(0xF22626FF, true, true);
    /**
     * Red outline: how far something reaches for its targets, without hurting the whole area.
     */
    public static final AreaLook REACH = new AreaLook(0xF22626FF, false, true);
    /**
     * Green, filled: where allies get healed.
     */
    public static final AreaLook HEALING = new AreaLook(0x59E673FF, true, true);
}
