package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.physics.GroundDepthComponent;
import io.github.asdru22.fridium.components.render.*;
import io.github.asdru22.fridium.content.props.PropDef;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.looks.PropSprites;
import io.github.asdru22.fridium.looks.UiSprites;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.MapMark;
import io.github.asdru22.fridium.sounds.SoundRef;

import java.util.Map;

/**
 * {@link NetKind#PROP}: anything standing in the level that a {@link PropDef} describes, drawn, hovered and heard as it
 * says, with how far it reaches shown on the floor or as a dome if the server sent that. What only one prop has is its
 * {@link PropPart}, so a new prop needs nothing here unless it has something no other does.
 */
final class PropVisuals implements ReplicaVisuals {
    private final PropSprites sprites;
    private final UiSprites ui;
    private final Map<PropDef, PropPart> parts;

    PropVisuals(PropSprites sprites, UiSprites ui) {
        this.sprites = sprites;
        this.ui = ui;
        parts = Map.of(Props.DOOR, new DoorPart(sprites, ui), Props.CAMPFIRE, new AshesPart(),
            Props.NPC, new NpcPart(), Props.GRAVE, new GravePart(), Props.TOTEM, new TotemPart());
    }

    @Override
    public void build(World world, Entity e, Protocol.EntityState s, boolean own) {
        var def = Props.get(s.look);
        var picture = def.look().of(s.names);
        var drawn = sprites.animation(picture);
        e.addComponent(VisualComponent.class, picture.character()
            ? VisualComponent.outlined(drawn, VisualComponent.ACTOR) : VisualComponent.of(drawn, VisualComponent.ACTOR));
        if (!def.upright()) e.addComponent(GroundDepthComponent.class, new GroundDepthComponent());
        if (def.shadow() > 0) e.addComponent(ShadowComponent.class, new ShadowComponent(def.shadow(), Iso.FEET));
        if (def.mark() != 0) e.addComponent(MapMarkComponent.class, new MapMarkComponent(MapMark.prop(def.mark())));
        if (def.reach() != null) e.addComponent(HoverTargetComponent.class, new HoverTargetComponent(def.reach()));
        if (def.hold() != null)
            e.addComponent(HoldToUseComponent.class, new HoldToUseComponent(ui.cursor(def.hold().cursor())));
        if (s.radius > 0) e.addComponent(AreaIndicatorComponent.class, new AreaIndicatorComponent());
        if (s.domeRadius > 0) e.addComponent(DomeIndicatorComponent.class, new DomeIndicatorComponent());
        var part = parts.get(def);
        if (part != null) part.add(e, def, s);
    }

    @Override
    public SoundRef arrival(String look) {
        return Props.get(look).arrival();
    }

    @Override
    public SoundRef departure(String look) {
        return Props.get(look).departure();
    }
}
