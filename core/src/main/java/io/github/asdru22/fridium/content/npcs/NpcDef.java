package io.github.asdru22.fridium.content.npcs;

import io.github.asdru22.fridium.sprites.SpriteRef;

/**
 * One kind of NPC: someone who stands in a room and deals with heroes. It has no health and no team, so nothing hurts it
 * and mobs do not see it, and heroes and mobs walk through it. Its name is {@code npc.<id>.name} in the bundle.
 *
 * @param id     name in maps and over the network
 * @param sprite how it stands there
 * @param window what a click on it opens
 */
public record NpcDef(String id, SpriteRef sprite, NpcWindow window) {
    /**
     * An NPC that registers itself in {@link Npcs}, so only call it for a constant there.
     */
    static NpcDef of(String id, SpriteRef sprite, NpcWindow window) {
        return Npcs.REGISTRY.register(new NpcDef(id, sprite, window));
    }
}
