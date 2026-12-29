package io.github.asdru22.fridium.render;

import com.badlogic.gdx.graphics.Color;

/**
 * Colours shared by the bars, the HUD and the damage numbers, so they match. Never change them in place.
 */
public final class Palette {
    /**
     * Dark outline around bars.
     */
    public static final Color OUTLINE = new Color(0.08f, 0.05f, 0.1f, 0.85f);
    /**
     * Light trail of what a bar just lost.
     */
    public static final Color TRAIL = new Color(1f, 0.92f, 0.7f, 1f);
    /**
     * Fill of a health bar.
     */
    public static final Color HEALTH = new Color(0.86f, 0.2f, 0.22f, 1f);
    /**
     * Fill of the health bar of an ally: another player's hero, a pet or a totem.
     */
    public static final Color ALLY_HEALTH = new Color(0.35f, 0.8f, 0.35f, 1f);
    /**
     * Part of a health bar standing for a shield that takes damage before health does.
     */
    public static final Color ABSORB = new Color(0.75f, 0.88f, 1f, 1f);
    /**
     * Number of health given back.
     */
    public static final Color HEAL = new Color(0.4f, 0.95f, 0.45f, 1f);
    /**
     * Number of damage dealt.
     */
    public static final Color POPUP_DAMAGE = Color.WHITE;
    /**
     * Number of damage dealt once a crit landed.
     */
    public static final Color POPUP_CRIT = new Color(1f, 0.55f, 0.08f, 1f);
    /**
     * Number of damage the player takes, crit or not, so it never reads as damage dealt.
     */
    public static final Color POPUP_PLAYER_HURT = new Color(1f, 0.2f, 0.2f, 1f);
    /**
     * "DODGE!" over a dodged hit.
     */
    public static final Color POPUP_DODGE = new Color(0.55f, 0.85f, 1f, 1f);
    /**
     * "BLOCK!" over a blocked hit.
     */
    public static final Color POPUP_BLOCK = new Color(1f, 0.9f, 0.45f, 1f);
    /**
     * The see-through wall where a raised guard blocks, like the "BLOCK!" over what it blocked.
     */
    public static final Color GUARD_WALL = new Color(1f, 0.85f, 0.2f, 1f);
    /**
     * The line on the floor between two linked mobs.
     */
    public static final Color LINK = new Color(1f, 0.45f, 0.2f, 0.8f);
    /**
     * The rope of a grappling hook, its shaded side, and the hook's metal and its outline.
     */
    public static final Color ROPE = new Color(0.85f, 0.7f, 0.45f, 1f);
    public static final Color ROPE_SHADE = new Color(0.45f, 0.3f, 0.18f, 1f);
    public static final Color HOOK = new Color(0.86f, 0.89f, 0.94f, 1f);
    public static final Color HOOK_SHADE = new Color(0.16f, 0.17f, 0.24f, 1f);
    /**
     * An electric wire, the glow around it, and the pegs it hangs from with their outline.
     */
    public static final Color WIRE = new Color(0.93f, 1f, 1f, 1f);
    public static final Color WIRE_GLOW = new Color(0.25f, 0.65f, 1f, 0.5f);
    public static final Color WIRE_PEG = new Color(0.62f, 0.66f, 0.76f, 1f);
    public static final Color WIRE_PEG_EDGE = new Color(0.16f, 0.17f, 0.24f, 1f);
    /**
     * The lane on the floor a mob is about to rush along, before opacity.
     */
    public static final Color RUSH_LANE = new Color(0.95f, 0.15f, 0.15f, 1f);
    /**
     * Dark empty part of a health bar.
     */
    public static final Color BAR_BACK = new Color(0.12f, 0.1f, 0.2f, 1f);
    /**
     * Square holding an enemy's level, at the left end of its health bar.
     */
    public static final Color LEVEL_BADGE = new Color(0.75f, 0.15f, 0.2f, 1f);
    /**
     * Soft shadow one font pixel under text.
     */
    public static final Color BLACK_TEXT = new Color(0.08f, 0.05f, 0.1f, 1);


    public static final Color SHADOW = new Color(0.08f, 0.05f, 0.1f, 0.55f);
    public static final Color WHITE_SHADOW = new Color(0.92f, 0.95f, 0.9f, 0.55f);

    /**
     * Background of windows drawn over the game, such as the skill tree.
     */
    public static final Color PANEL = new Color(0.1f, 0.1f, 0.16f, 0.96f);
    /**
     * The ">:(" over a mob that was just taunted.
     */
    public static final Color TAUNT_MARK = new Color(1f, 0.85f, 0.2f, 1f);
    /**
     * Something earned or unlocked, and the headings over a window.
     */
    public static final Color GOLD = new Color(0.95f, 0.8f, 0.3f, 1f);
    /**
     * Something that can be done now.
     */
    public static final Color READY = new Color(0.45f, 0.85f, 0.5f, 1f);
    /**
     * Something out of reach for now.
     */
    public static final Color LOCKED = new Color(0.35f, 0.36f, 0.43f, 1f);
    /**
     * {@link #READY} while the mouse presses it.
     */
    public static final Color PRESSED = new Color(0.3f, 0.65f, 0.38f, 1f);
    /**
     * An enchantment, in an item's tooltip.
     */
    public static final Color ENCHANT = new Color(0.75f, 0.55f, 1f, 1f);
    /**
     * Explaining text under a line, such as what an enchantment does in the detailed tooltip.
     */
    public static final Color DETAIL = new Color(0.72f, 0.73f, 0.8f, 1f);
    /**
     * An item's lore, in its tooltip.
     */
    public static final Color LORE = new Color(0.55f, 0.55f, 0.6f, 1f);
    /**
     * A refusal, such as a requirement not met.
     */
    public static final Color DENIED = new Color(1f, 0.4f, 0.4f, 1f);
    /**
     * The XP bar towards the next level, empty and filled, and the level number.
     */
    public static final Color XP_EMPTY = new Color(0.1f, 0.2f, 0.12f, 1f);
    public static final Color XP_FILL = new Color(0.45f, 0.9f, 0.4f, 1f);

    /**
     * Menus: what is behind them, their title, and hints and texts less important than the rest.
     */
    public static final Color BACKDROP = new Color(0.14f, 0.15f, 0.2f, 1f);
    public static final Color TITLE = new Color(1f, 0.85f, 0.4f, 1f);
    public static final Color DIM = new Color(0.75f, 0.76f, 0.85f, 1f);

    /**
     * The empty part of the attack cooldown bar.
     */
    public static final Color COOLDOWN_EMPTY = new Color(0.2f, 0.2f, 0.25f, 1f);
    /**
     * The bar of a Light Beam being charged, and its part beyond full: the beam's glow, then gold.
     */
    public static final Color CHARGE = new Color(0.3f, 0.85f, 1f, 1f);
    public static final Color OVERCHARGE = new Color(1f, 0.85f, 0.3f, 1f);

    /**
     * One colour per player of a game, by seat: their share of a split bar in the game summary. As many as
     * {@link io.github.asdru22.fridium.server.Room#MAX_PLAYERS}.
     */
    private static final Color[] PLAYERS = {
        new Color(0.35f, 0.6f, 1f, 1f),
        new Color(0.95f, 0.45f, 0.3f, 1f),
        new Color(0.45f, 0.85f, 0.5f, 1f),
        new Color(0.85f, 0.55f, 0.95f, 1f),
    };

    /**
     * The colour of the player at {@code seat}, counted from 0; seats past the last colour reuse them.
     */
    public static Color player(int seat) {
        return PLAYERS[seat % PLAYERS.length];
    }

    private Palette() {
    }
}
