package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.physics.GroundDepthComponent;
import io.github.asdru22.fridium.components.render.HoverTargetComponent;
import io.github.asdru22.fridium.components.render.ItemLabelComponent;
import io.github.asdru22.fridium.components.render.MapMarkComponent;
import io.github.asdru22.fridium.components.render.ShadowComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.CharacterSprites;
import io.github.asdru22.fridium.entities.Npc;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.MapMark;
import io.github.asdru22.fridium.text.Text;

/**
 * {@link NetKind#NPC}: an NPC idling on the floor, outlined like every character, its name over it while the cursor is on it.
 */
final class NpcVisuals implements ReplicaVisuals {
    private final CharacterSprites sprites;

    NpcVisuals(CharacterSprites sprites) {
        this.sprites = sprites;
    }

    @Override
    public void build(World world, Entity e, Protocol.EntityState s, boolean own) {
        var def = Npcs.get(s.look);
        e.addComponent(HoverTargetComponent.class, new HoverTargetComponent(Npc.REACH))
            .addComponent(ItemLabelComponent.class, new ItemLabelComponent(Text.npc(def)))
            .addComponent(GroundDepthComponent.class, new GroundDepthComponent())
            .addComponent(ShadowComponent.class, new ShadowComponent(9, Iso.FEET))
            .addComponent(MapMarkComponent.class, new MapMarkComponent(MapMark.NPC))
            .addComponent(VisualComponent.class,
                VisualComponent.outlined(sprites.idle(def.sprite()), VisualComponent.ACTOR));
    }
}
