package io.github.asdru22.fridium.content.decos;

import io.github.asdru22.fridium.sprites.SpriteRef;

/**
 * One kind of decoration, such as a tuft of grass or a bush: a picture on top of a tile of a
 * {@link io.github.asdru22.fridium.content.level.Level}, at most one per tile. Only looks: actors walk through it,
 * nothing collides with it or interacts with it, and the server never reads it.
 *
 * @param id     name in saved maps and over the network
 * @param sprite drawn as a block would be on top of its tile's stack, so it stands on the tile's top
 */
public record DecoDef(String id, SpriteRef sprite) {
    /**
     * A decoration that registers itself in {@link Decos}, so only call it for a constant there.
     */
    static DecoDef of(String id, SpriteRef sprite) {
        return Decos.REGISTRY.register(new DecoDef(id, sprite));
    }
}
