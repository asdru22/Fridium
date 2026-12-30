package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.components.render.ItemLabelComponent;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.content.props.PropDef;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.text.Text;

/**
 * {@link Props#NPC}: its name over it while the cursor is on it.
 */
final class NpcPart implements PropPart {
    @Override
    public void add(Entity e, PropDef def, Protocol.EntityState s) {
        e.addComponent(ItemLabelComponent.class, new ItemLabelComponent(Text.npc(Npcs.get(s.names))));
    }
}
