package io.github.asdru22.fridium.components.npc;

import io.github.asdru22.fridium.content.npcs.NpcDef;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side: who an NPC is, and so what a click on it opens.
 */
public record NpcComponent(NpcDef def) implements Component {
}
