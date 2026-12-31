package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.text.Text;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.physics.GroundDepthComponent;
import io.github.asdru22.fridium.components.render.HoverTargetComponent;
import io.github.asdru22.fridium.components.render.ItemLabelComponent;
import io.github.asdru22.fridium.components.render.LightBeamComponent;
import io.github.asdru22.fridium.components.render.ShadowComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.looks.InventorySprites;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.RarityLooks;

/**
 * {@link NetKind#ITEM}: an item lying on the floor, drawn with its inventory icon and named when hovered.
 */
final class ItemVisuals implements ReplicaVisuals {
    private final InventorySprites items;

    ItemVisuals(InventorySprites items) {
        this.items = items;
    }

    @Override
    public void build(World world, Entity e, Protocol.EntityState s, boolean own) {
        var def = Items.get(s.look);
        var sprite = new AtlasSprite(items.item(def));
        e.addComponent(HoverTargetComponent.class, new HoverTargetComponent(ItemDef.REACH))
            .addComponent(ItemLabelComponent.class, new ItemLabelComponent(Text.item(def), def.rarity()))
            .addComponent(LightBeamComponent.class, new LightBeamComponent(RarityLooks.color(def.rarity()),
                RarityLooks.beamHeight(def.rarity()), InventorySprites.SIZE / 2f, 0))
            .addComponent(GroundDepthComponent.class, new GroundDepthComponent())
            .addComponent(ShadowComponent.class, new ShadowComponent(6, Iso.FEET, (InventorySprites.SIZE - 2 * Iso.SPRITE_CENTER) / 2))
            .addComponent(VisualComponent.class,
                VisualComponent.of(new Animation<>(1f, Array.with(sprite)), VisualComponent.ACTOR));
    }

    @Override
    public SoundRef arrival(String look) {
        return Sounds.LOOT_DROP;
    }
}
