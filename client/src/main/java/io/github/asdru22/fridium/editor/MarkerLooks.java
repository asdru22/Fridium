package io.github.asdru22.fridium.editor;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.components.physics.FacingComponent.Direction;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.entities.Door;
import io.github.asdru22.fridium.entities.DoorLook;
import io.github.asdru22.fridium.looks.ClientSprites;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.route.Exit;

import java.util.EnumMap;
import java.util.Map;

/**
 * How the creative mode draws each {@link MarkerKind}: a picture of what appears there. A new kind needs a look here;
 * the constructor refuses to finish without one per kind.
 */
final class MarkerLooks {
    private final Map<MarkerKind, Look> looks = new EnumMap<>(MarkerKind.class);
    /**
     * Kinds whose picture turns with the map, such as a door leaning on its wall; the rest always show their front.
     */
    private final Map<MarkerKind, Facing> facings = new EnumMap<>(MarkerKind.class);

    MarkerLooks(ClientSprites sprites) {
        var hero = sprites.characters().still(Heroes.of(HeroClass.PALADIN).look());
        var chest = sprites.props().chest();
        looks.put(MarkerKind.HERO, (map, ref, inView) -> hero);
        // The pool's first mob, so markers of different pools tell apart.
        looks.put(MarkerKind.MOB, (map, pool, inView) -> {
            return sprites.characters().still(map.firstEnemy(pool).orElse(Enemies.ORC).look());
        });
        looks.put(MarkerKind.CHEST, (map, ref, inView) -> chest);
        looks.put(MarkerKind.ITEM, (map, item, inView) -> sprites.inventory().item(Items.get(item)));
        looks.put(MarkerKind.NPC, (map, npc, inView) -> sprites.characters().still(Npcs.get(npc).sprite()));
        // A drawing for each side, as the game shows it; seen from behind, the side it would have from the front. The
        // look of the exit the marker names, open, else a wooden door.
        looks.put(MarkerKind.DOOR, (map, ref, inView) -> sprites.props()
            .door(Exit.wayNamed(ref).map(way -> way.look).orElse(DoorLook.WOODEN).open(), inView == null || inView.right));
        facings.put(MarkerKind.DOOR, Door::facing);
        looks.put(MarkerKind.CAMPFIRE, (map, ref, inView) -> sprites.props().campfire().first());
        for (var kind : MarkerKind.values()) {
            if (!looks.containsKey(kind)) throw new IllegalStateException("No editor look for marker " + kind.id);
            if (kind.turns != facings.containsKey(kind))
                throw new IllegalStateException("Marker " + kind.id + (kind.turns ? " turns without" : " has") + " a facing");
        }
    }

    /**
     * The picture of a {@code kind} marker naming {@code ref} (as {@link MarkerKind#ref} says, null if it names
     * nothing), looking {@code inView} in the view: null for the palette, and for kinds that look the same from
     * everywhere.
     */
    TextureRegion of(MarkerKind kind, EditorMap map, String ref, Direction inView) {
        return looks.get(kind).region(map, ref, inView);
    }

    /**
     * The way a {@code kind} marker turned {@code turn} quarter turns looks in the unturned view, as the game will show
     * what it stands for; null for kinds that look the same from everywhere.
     */
    Direction facing(MarkerKind kind, int turn) {
        var facing = facings.get(kind);
        return facing == null ? null : facing.of(turn);
    }

    private interface Facing {
        Direction of(int turn);
    }

    private interface Look {
        TextureRegion region(EditorMap map, String ref, Direction inView);
    }
}
