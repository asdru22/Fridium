package io.github.asdru22.fridium.content.route;

/**
 * A kind of thing a room may hold, as tuning names it. What it puts in a room is the server's
 * {@code server/route/Content} of the same kind.
 */
public enum ContentKind {
    FIGHT,
    BOSS,
    LOOT,
    MERCHANT,
    ENCHANTER,
    BLACKSMITH,
    DRUID,
    CAMPFIRE
}
