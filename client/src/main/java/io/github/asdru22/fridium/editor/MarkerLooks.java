package io.github.asdru22.fridium.editor;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.looks.ClientSprites;
import io.github.asdru22.fridium.progression.HeroClass;

import java.util.EnumMap;
import java.util.Map;

/**
 * How the creative mode draws each {@link MarkerKind}: a picture of what appears there. A new kind needs a look here;
 * the constructor refuses to finish without one per kind.
 */
final class MarkerLooks {
    private final Map<MarkerKind, Look> looks = new EnumMap<>(MarkerKind.class);

    MarkerLooks(ClientSprites sprites) {
        var hero = sprites.characters().still(Heroes.of(HeroClass.PALADIN).look());
        looks.put(MarkerKind.HERO, (map, ref) -> hero);
        // The pool's first mob, so markers of different pools tell apart.
        looks.put(MarkerKind.MOB, (map, pool) ->
            sprites.characters().still(map.firstEnemy(pool).orElse(Enemies.ORC).look()));
        looks.put(MarkerKind.ITEM, (map, item) -> sprites.inventory().item(Items.get(item)));
        for (var kind : MarkerKind.values())
            if (!looks.containsKey(kind)) throw new IllegalStateException("No editor look for marker " + kind.id);
    }

    /**
     * The picture of a {@code kind} marker naming {@code ref} (as {@link MarkerKind#ref} says, null if it names
     * nothing, or nothing is chosen yet).
     */
    TextureRegion of(MarkerKind kind, EditorMap map, String ref) {
        return looks.get(kind).region(map, ref);
    }

    private interface Look {
        TextureRegion region(EditorMap map, String ref);
    }
}
