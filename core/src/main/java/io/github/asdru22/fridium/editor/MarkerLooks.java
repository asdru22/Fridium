package io.github.asdru22.fridium.editor;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.WarriorWeapons;
import io.github.asdru22.fridium.entities.ClientSprites;
import io.github.asdru22.fridium.level.MarkerKind;
import io.github.asdru22.fridium.net.HeroClass;

import java.util.EnumMap;
import java.util.Map;

/**
 * How the creative mode draws each {@link MarkerKind}: a picture of what appears there. A new kind needs a look here;
 * the constructor refuses to finish without one per kind.
 */
final class MarkerLooks {
    private final Map<MarkerKind, Look> looks = new EnumMap<>(MarkerKind.class);

    MarkerLooks(ClientSprites sprites) {
        var hero = sprites.characters().still(Heroes.of(HeroClass.WARRIOR).look());
        var chest = sprites.props().chest();
        var item = sprites.inventory().item(WarriorWeapons.DULL_SWORD);
        looks.put(MarkerKind.HERO, (map, pool) -> hero);
        // The pool's first mob, so markers of different pools tell apart.
        looks.put(MarkerKind.MOB, (map, pool) -> {
            var enemy = map.firstEnemy(pool);
            return sprites.characters().still((enemy != null ? enemy : Enemies.ORC).look());
        });
        looks.put(MarkerKind.CHEST, (map, pool) -> chest);
        looks.put(MarkerKind.ITEM, (map, pool) -> item);
        var door = sprites.props().door();
        looks.put(MarkerKind.DOOR, (map, pool) -> door);
        for (var kind : MarkerKind.values())
            if (!looks.containsKey(kind)) throw new IllegalStateException("No editor look for marker " + kind.id);
    }

    /**
     * The picture of a {@code kind} marker naming {@code pool}, null if it names none.
     */
    TextureRegion of(MarkerKind kind, EditorMap map, String pool) {
        return looks.get(kind).region(map, pool);
    }

    private interface Look {
        TextureRegion region(EditorMap map, String pool);
    }
}
